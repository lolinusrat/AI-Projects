package com.enterprise.ai.runtime.inference;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.InferenceException;
import com.enterprise.ai.runtime.common.inference.InferenceResult;
import com.enterprise.ai.runtime.common.model.StreamChunk;
import com.enterprise.ai.runtime.common.policy.RoutingPolicy;
import com.enterprise.ai.runtime.common.spi.InferenceExecutor;
import com.enterprise.ai.runtime.inference.gateway.GatewayMapper;
import com.enterprise.ai.runtime.inference.gateway.GatewayProtocol;
import com.enterprise.ai.runtime.inference.gateway.ModelGatewayClient;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.reactor.circuitbreaker.operator.CircuitBreakerOperator;
import io.github.resilience4j.reactor.retry.RetryOperator;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicBoolean;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Executes inference against the Model Gateway, applying the routing policy's
 * resilience semantics.
 *
 * <p>The orchestrator never calls the gateway client directly. Fronting it here
 * gives one place behind which blocking, streaming, batch, tool-calling and
 * agent inference can each be added without the orchestrator changing shape, and
 * one place where retry, timeout and fallback are applied consistently to all of
 * them.
 *
 * <h2>Retry and streaming</h2>
 *
 * <p>The two paths differ in a way that is easy to get wrong. A blocking call can
 * be retried freely: nothing has been delivered, so a second attempt is
 * invisible to the caller. A stream can only be retried <em>before its first
 * chunk reaches the subscriber</em>. After that, retrying would replay text the
 * caller has already rendered, producing a duplicated answer — so once bytes are
 * out, a failure is a failure.
 *
 * <h2>Circuit breakers</h2>
 *
 * <p>Scoped per operation. Streaming failures must not open the breaker for
 * blocking calls: they exercise different gateway paths, different connection
 * behaviour and different timeouts, and conflating them takes out healthy
 * traffic on the evidence of an unrelated failure.
 */
public class DefaultInferenceExecutor implements InferenceExecutor {

    private static final Logger log = LoggerFactory.getLogger(DefaultInferenceExecutor.class);

    private static final String BREAKER_CHAT = "model-gateway-chat";
    private static final String BREAKER_STREAM = "model-gateway-stream";

    private final ModelGatewayClient gateway;
    private final GatewayMapper mapper;
    private final CircuitBreakerRegistry breakers;
    private final RuntimeInferenceProperties properties;

    public DefaultInferenceExecutor(ModelGatewayClient gateway, GatewayMapper mapper,
                                    CircuitBreakerRegistry breakers,
                                    RuntimeInferenceProperties properties) {
        this.gateway = gateway;
        this.mapper = mapper;
        this.breakers = breakers;
        this.properties = properties;
    }

    @Override
    public Mono<InferenceResult> execute(ExecutionContext context) {
        RoutingPolicy routing = context.requirePolicies().routing();
        GatewayProtocol.InferenceRequest request = mapper.toRequest(context, false);
        CircuitBreaker breaker = breakers.circuitBreaker(BREAKER_CHAT);

        return attempt(request, routing.requestTimeout())
                .transformDeferred(RetryOperator.of(retryFor(routing)))
                .transformDeferred(CircuitBreakerOperator.of(breaker))
                .onErrorResume(failure -> fallback(context, routing, request, failure))
                .map(mapper::toResult)
                .doOnNext(result -> record(context, result));
    }

    private Mono<GatewayProtocol.InferenceResponse> attempt(GatewayProtocol.InferenceRequest request,
                                                            Duration timeout) {
        return Mono.defer(() -> gateway.chat(request, timeout));
    }

    /**
     * Re-runs the request against the routing policy's fallback profile.
     *
     * <p>Deliberately a <em>profile</em> fallback, not a provider fallback.
     * Choosing another provider for the same profile is the gateway's job — it
     * knows which vendors are healthy. Deciding that a failed
     * {@code enterprise-chat} call is worth retrying on {@code cheap-batch} is a
     * judgement about the business value of the request, which the gateway has no
     * way to make.
     *
     * <p>Only retryable failures fall back. Re-running a request that was refused
     * on policy grounds against a second profile would be an attempt to launder
     * the refusal.
     */
    private Mono<GatewayProtocol.InferenceResponse> fallback(ExecutionContext context,
                                                             RoutingPolicy routing,
                                                             GatewayProtocol.InferenceRequest request,
                                                             Throwable failure) {
        if (!routing.hasFallback() || !isRetryable(failure)) {
            return Mono.error(failure);
        }
        log.warn("profile {} failed for request {}, falling back to {}: {}",
                routing.modelProfile(), context.requestId(), routing.fallbackProfile(), failure.toString());
        context.putMetadata("routing.fallback", routing.fallbackProfile());

        return gateway.chat(mapper.withProfile(request, routing.fallbackProfile()),
                routing.requestTimeout());
    }

    @Override
    public Flux<StreamChunk> stream(ExecutionContext context) {
        RoutingPolicy routing = context.requirePolicies().routing();
        GatewayProtocol.InferenceRequest request = mapper.toRequest(context, true);
        CircuitBreaker breaker = breakers.circuitBreaker(BREAKER_STREAM);

        // Tracks whether anything has reached the subscriber yet. Once it has, a
        // retry would replay already-rendered text.
        AtomicBoolean delivered = new AtomicBoolean(false);

        return gateway.stream(request)
                .transformDeferred(CircuitBreakerOperator.of(breaker))
                .retryWhen(reactor.util.retry.Retry
                        .backoff(routing.maxAttempts() - 1L, properties.getInitialBackoff())
                        .jitter(properties.getJitter())
                        .filter(failure -> !delivered.get() && isRetryable(failure))
                        .onRetryExhaustedThrow((spec, signal) -> signal.failure()))
                .concatMap(event -> toChunk(context, event, delivered))
                .doOnCancel(() -> log.debug("stream cancelled by subscriber for request {}",
                        context.requestId()));
    }

    private Flux<StreamChunk> toChunk(ExecutionContext context, GatewayProtocol.StreamEvent event,
                                      AtomicBoolean delivered) {
        return switch (event.type() == null ? "" : event.type()) {
            case GatewayProtocol.StreamEvent.TYPE_DELTA -> {
                String text = event.text();
                if (text == null || text.isEmpty()) {
                    yield Flux.empty();
                }
                delivered.set(true);
                yield Flux.just(new StreamChunk.Delta(text));
            }
            case GatewayProtocol.StreamEvent.TYPE_FINAL -> {
                StreamChunk.Terminal terminal = mapper.toTerminal(event);
                // Accounting is attached to the context here rather than by the
                // subscriber, so a caller that cancels immediately after the final
                // chunk is still metered.
                context.addTokenUsage(terminal.usage());
                context.addCost(terminal.cost());
                annotate(context, terminal.provider(), terminal.model());
                yield Flux.just(terminal);
            }
            case GatewayProtocol.StreamEvent.TYPE_ERROR -> Flux.error(toException(event));
            default ->
                // Unknown event types are ignored so the gateway can add new ones
                // without breaking a runtime that has not been redeployed.
                Flux.empty();
        };
    }

    private InferenceException toException(GatewayProtocol.StreamEvent event) {
        GatewayProtocol.GatewayError error = event.error();
        if (error == null) {
            return new InferenceException("model-gateway", null, false,
                    "the model gateway reported a stream error with no detail", null);
        }
        return new InferenceException(error.provider(), error.providerStatus(),
                Boolean.TRUE.equals(error.retryable()), error.message(), null);
    }

    private void record(ExecutionContext context, InferenceResult result) {
        context.addTokenUsage(result.usage());
        context.addCost(result.cost());
        annotate(context, result.provider(), result.model());
    }

    private void annotate(ExecutionContext context, String provider, String model) {
        if (provider != null) {
            context.putMetadata("provider", provider);
        }
        if (model != null) {
            context.putMetadata("model", model);
        }
    }

    /**
     * The retry policy for blocking calls.
     *
     * <p>Exponential backoff with jitter: without randomisation every instance in
     * a fleet retries in lockstep and recreates the spike that caused the
     * failure. Only failures the gateway marked retryable are retried, so a
     * refused policy or a malformed response is not attempted three times.
     */
    private Retry retryFor(RoutingPolicy routing) {
        return Retry.of("model-gateway-" + routing.modelProfile(), RetryConfig.custom()
                .maxAttempts(routing.maxAttempts())
                .intervalFunction(io.github.resilience4j.core.IntervalFunction
                        .ofExponentialRandomBackoff(properties.getInitialBackoff(),
                                properties.getBackoffMultiplier(), properties.getJitter()))
                .retryOnException(DefaultInferenceExecutor::isRetryable)
                .build());
    }

    private static boolean isRetryable(Throwable failure) {
        return failure instanceof InferenceException inference && inference.retryable();
    }
}
