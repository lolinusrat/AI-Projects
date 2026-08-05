package com.enterprise.gateway.routing;

import com.enterprise.gateway.common.error.GatewayException;
import com.enterprise.gateway.common.error.ProviderUnavailableException;
import com.enterprise.gateway.common.model.RoutingAttempt;
import com.enterprise.gateway.common.model.StreamChunk;
import com.enterprise.gateway.health.ProviderHealthMonitor;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Walks the routed candidates until one answers.
 *
 * <p>Failover here means <em>a different deployment</em>, never a retry against
 * the same one. Retrying the same endpoint after a 500 is what a client library
 * does; a gateway that has three vendors configured should use the second one.
 * Retrying in place also interacts badly with the circuit breaker, which is
 * simultaneously trying to take that endpoint out of rotation.
 *
 * <h2>When failover does not happen</h2>
 *
 * <ul>
 *   <li><strong>Non-retryable failures stop immediately.</strong> A prompt over
 *       the context window, a rejected credential, an unsupported capability —
 *       none of these get better on a second provider, and trying anyway turns
 *       one clear error into three slow ones.
 *   <li><strong>Streams that have already emitted.</strong> Once a token has
 *       reached the caller, restarting on another provider would duplicate the
 *       prefix and splice two different generations together. Past that point
 *       the only honest thing to do is report the failure in-band.
 * </ul>
 */
public class ModelFailoverService {

    private static final Logger log = LoggerFactory.getLogger(ModelFailoverService.class);

    private final ProviderHealthMonitor healthMonitor;

    public ModelFailoverService(ProviderHealthMonitor healthMonitor) {
        this.healthMonitor = Objects.requireNonNull(healthMonitor, "healthMonitor must not be null");
    }

    /**
     * Runs {@code attempt} against candidates in order until one succeeds.
     *
     * @param ordered candidates from {@link ProviderRouter#route}
     * @param policy  the profile's policy, which caps the attempt count
     * @param attempt what to do with a candidate
     * @return the first success, with the trail of everything tried
     */
    public <T> Mono<Outcome<T>> execute(List<ResolvedTarget> ordered, RoutingPolicy policy,
                                        Function<ResolvedTarget, Mono<T>> attempt) {
        int limit = Math.min(ordered.size(), policy.effectiveMaxAttempts());
        List<RoutingAttempt> trail = new ArrayList<>();
        return attemptFrom(ordered, limit, 0, attempt, trail);
    }

    private <T> Mono<Outcome<T>> attemptFrom(List<ResolvedTarget> ordered, int limit, int index,
                                             Function<ResolvedTarget, Mono<T>> attempt,
                                             List<RoutingAttempt> trail) {
        if (index >= limit) {
            return Mono.error(exhausted(ordered, limit, trail));
        }
        ResolvedTarget target = ordered.get(index);
        long startedAt = System.nanoTime();

        return attempt.apply(target)
                .map(result -> {
                    Duration latency = elapsed(startedAt);
                    healthMonitor.recordSuccess(target.providerId(), target.deploymentId(), latency);
                    trail.add(RoutingAttempt.success(target.providerId(), target.deploymentId(),
                            target.model(), latency));
                    return new Outcome<>(result, target, List.copyOf(trail), index + 1);
                })
                .onErrorResume(error -> {
                    Duration latency = elapsed(startedAt);
                    recordFailure(target, latency, error, trail);

                    if (!shouldFailOver(error) || index + 1 >= limit) {
                        return Mono.error(summarise(ordered, limit, trail, error));
                    }
                    log.info("failing over from {} after {}: {}",
                            target.qualifiedId(), error.getClass().getSimpleName(), error.getMessage());
                    return attemptFrom(ordered, limit, index + 1, attempt, trail);
                });
    }

    /**
     * Runs a streamed attempt, failing over only until the first chunk is delivered.
     *
     * <p>The delivered-chunk count is the whole mechanism. An error arriving before
     * any element means the provider never started, so another can be tried
     * transparently. An error after that means a partial answer is already with
     * the caller, and the stream can only be terminated honestly.
     */
    public Flux<StreamChunk> executeStream(List<ResolvedTarget> ordered, RoutingPolicy policy,
                                           Function<ResolvedTarget, Flux<StreamChunk>> attempt,
                                           List<RoutingAttempt> trail) {
        int limit = Math.min(ordered.size(), policy.effectiveMaxAttempts());
        return streamFrom(ordered, limit, 0, attempt, trail);
    }

    private Flux<StreamChunk> streamFrom(List<ResolvedTarget> ordered, int limit, int index,
                                         Function<ResolvedTarget, Flux<StreamChunk>> attempt,
                                         List<RoutingAttempt> trail) {
        if (index >= limit) {
            return Flux.error(exhausted(ordered, limit, trail));
        }
        ResolvedTarget target = ordered.get(index);
        long startedAt = System.nanoTime();
        AtomicInteger delivered = new AtomicInteger();

        return attempt.apply(target)
                .doOnNext(chunk -> delivered.incrementAndGet())
                .doOnComplete(() -> {
                    if (delivered.get() > 0) {
                        Duration latency = elapsed(startedAt);
                        healthMonitor.recordSuccess(target.providerId(), target.deploymentId(), latency);
                        trail.add(RoutingAttempt.success(target.providerId(), target.deploymentId(),
                                target.model(), latency));
                    }
                })
                .onErrorResume(error -> {
                    Duration latency = elapsed(startedAt);
                    recordFailure(target, latency, error, trail);

                    if (delivered.get() > 0) {
                        // Chunks are already with the caller. Reporting in band keeps
                        // whatever was delivered and still tells them it is incomplete.
                        log.warn("stream from {} failed after {} chunks had been delivered: {}",
                                target.qualifiedId(), delivered.get(), error.getMessage());
                        return Flux.just(StreamChunk.error(codeOf(error), error.getMessage()));
                    }
                    if (!shouldFailOver(error) || index + 1 >= limit) {
                        return Flux.error(summarise(ordered, limit, trail, error));
                    }
                    log.info("failing over stream from {} before first chunk: {}",
                            target.qualifiedId(), error.getMessage());
                    return streamFrom(ordered, limit, index + 1, attempt, trail);
                });
    }

    private void recordFailure(ResolvedTarget target, Duration latency, Throwable error,
                               List<RoutingAttempt> trail) {
        healthMonitor.recordFailure(target.providerId(), target.deploymentId(), latency, error);
        trail.add(RoutingAttempt.failure(target.providerId(), target.deploymentId(), target.model(),
                latency, codeOf(error), error.getMessage()));
    }

    /**
     * Chooses between the original failure and a summary of everything tried.
     *
     * <p>Summarising is only an improvement when there was something to
     * summarise. With a single candidate — a profile with one route, or one
     * whose policy disables failover — the original error is strictly more
     * informative: a rate limit reported as {@code ProviderUnavailable} loses
     * both its 429 status and its {@code Retry-After}, and the caller ends up
     * treating a deployment that is merely busy as one that is down.
     *
     * <p>So the wrapper is used only when more than one deployment actually
     * failed, which is the case it was written for.
     */
    private static Throwable summarise(List<ResolvedTarget> ordered, int limit,
                                       List<RoutingAttempt> trail, Throwable error) {
        boolean triedSeveral = trail.stream()
                .filter(attempt -> attempt.outcome() == RoutingAttempt.Outcome.FAILED)
                .count() > 1;
        return triedSeveral && isRetryable(error) ? exhausted(ordered, limit, trail) : error;
    }

    private static boolean shouldFailOver(Throwable error) {
        return isRetryable(error);
    }

    private static boolean isRetryable(Throwable error) {
        return error instanceof GatewayException gatewayException && gatewayException.retryable();
    }

    private static String codeOf(Throwable error) {
        return error instanceof GatewayException gatewayException
                ? gatewayException.errorCode().wireType()
                : "provider_error";
    }

    private static ProviderUnavailableException exhausted(List<ResolvedTarget> ordered, int limit,
                                                          List<RoutingAttempt> trail) {
        List<String> attempted = ordered.subList(0, Math.min(limit, ordered.size())).stream()
                .map(ResolvedTarget::qualifiedId)
                .toList();
        String detail = trail.stream()
                .map(a -> a.providerId() + "/" + a.deploymentId() + ": " + a.errorCode())
                .reduce((a, b) -> a + "; " + b)
                .orElse("no attempts made");
        return new ProviderUnavailableException(
                "every candidate deployment failed (" + detail + ")", attempted);
    }

    private static Duration elapsed(long startedAtNanos) {
        return Duration.ofNanos(System.nanoTime() - startedAtNanos);
    }

    /**
     * A successful execution together with how it was reached.
     *
     * @param result       what the provider returned
     * @param target       the deployment that answered
     * @param trail        every attempt, in order
     * @param attempts     how many provider calls were made
     */
    public record Outcome<T>(T result, ResolvedTarget target, List<RoutingAttempt> trail, int attempts) {
    }
}
