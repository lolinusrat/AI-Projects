package com.enterprise.gateway.ratelimit;

import com.enterprise.gateway.common.error.ProviderRateLimitedException;
import com.enterprise.gateway.common.error.QuotaExceededException;
import java.time.Duration;
import java.util.Objects;
import reactor.core.publisher.Mono;

/**
 * Admits or refuses a request against every limit that applies to it.
 *
 * <p>Four ceilings, checked in a deliberate order — cheapest and most local
 * first, so an inevitable refusal costs as little as possible:
 *
 * <ol>
 *   <li><strong>Concurrency</strong>, an in-process semaphore. Free, and the
 *       limit most likely to bite first under a burst.
 *   <li><strong>Application quota</strong>, one Redis call. Checked before the
 *       provider's budget because a runaway application should be refused on its
 *       own account rather than after consuming shared vendor budget.
 *   <li><strong>Provider RPM</strong>, one Redis call.
 *   <li><strong>Provider TPM</strong>, one Redis call, charged against an
 *       estimate and settled afterwards.
 * </ol>
 *
 * <p>Every refusal unwinds what earlier checks took. Without that, a request
 * refused at the TPM stage would leak the RPM token and the concurrency slot it
 * had already acquired, and a deployment sitting at its token ceiling would
 * bleed request budget on every rejection until it appeared to be at its
 * request ceiling too — an unusually confusing incident to diagnose.
 *
 * <p>The distinction between the two exceptions raised here matters to the
 * router: {@link ProviderRateLimitedException} means <em>this deployment</em> is
 * full and another may not be, so failover is worth trying;
 * {@link QuotaExceededException} means the application is out of budget
 * everywhere, and failover would only spend a second provider's capacity to
 * produce the same refusal.
 */
public class RateLimitManager {

    /** The window every per-minute ceiling refills over. */
    public static final Duration WINDOW = Duration.ofMinutes(1);

    private final RateLimiter limiter;
    private final ConcurrencyLimiter concurrencyLimiter;

    public RateLimitManager(RateLimiter limiter, ConcurrencyLimiter concurrencyLimiter) {
        this.limiter = Objects.requireNonNull(limiter, "limiter must not be null");
        this.concurrencyLimiter = Objects.requireNonNull(concurrencyLimiter, "concurrencyLimiter must not be null");
    }

    /**
     * Admits a request, or fails with the exception describing which ceiling refused it.
     *
     * @param deployment      the deployment's own ceilings
     * @param applicationQuota the calling application's ceilings; pass
     *                         {@link LimitSpec#unlimited} when the application has none
     * @param estimatedTokens  the token cost to reserve, from {@code TokenMeter.reservationFor}
     * @return a lease that must be settled or released
     */
    public Mono<RateLimitLease> acquire(LimitSpec deployment, LimitSpec applicationQuota, long estimatedTokens) {
        RateLimitLease.Builder lease = new RateLimitLease.Builder();

        return acquireConcurrency(deployment, lease)
                .then(Mono.defer(() -> acquireApplicationQuota(applicationQuota, estimatedTokens, lease)))
                .then(Mono.defer(() -> acquireProviderRpm(deployment, lease)))
                .then(Mono.defer(() -> acquireProviderTpm(deployment, estimatedTokens, lease)))
                // fromSupplier, not thenReturn: thenReturn evaluates its argument when
                // the pipeline is assembled, which is before any of the steps above have
                // run. The lease would then be built empty — no concurrency slot to
                // release and no reservation to settle — and every slot would leak.
                .then(Mono.fromSupplier(lease::build))
                .onErrorResume(error -> lease.unwind().then(Mono.error(error)));
    }

    private Mono<Void> acquireConcurrency(LimitSpec deployment, RateLimitLease.Builder lease) {
        return concurrencyLimiter.tryAcquire(deployment.key(), deployment.maxConcurrent())
                .switchIfEmpty(Mono.error(() -> new ProviderRateLimitedException(
                        RateLimitDecision.SCOPE_CONCURRENCY,
                        "deployment '" + deployment.key() + "' is at its concurrency ceiling of "
                                + deployment.maxConcurrent(),
                        // No useful wait hint: a slot frees when some other request finishes,
                        // and how long that takes is a property of the model, not of the limiter.
                        Duration.ofMillis(250))))
                .doOnNext(lease::concurrency)
                .then();
    }

    private Mono<Void> acquireApplicationQuota(LimitSpec quota, long estimatedTokens,
                                               RateLimitLease.Builder lease) {
        if (!quota.hasAnyLimit()) {
            return Mono.empty();
        }
        Mono<Void> requests = quota.requestsPerMinute() <= 0 ? Mono.empty()
                : limiter.tryAcquire("app-rpm:" + quota.key(), 1, quota.requestsPerMinute(),
                        WINDOW, RateLimitDecision.SCOPE_APPLICATION)
                .flatMap(decision -> {
                    if (!decision.allowed()) {
                        return Mono.error(new QuotaExceededException(quota.key(),
                                quota.requestsPerMinute(), decision.retryAfter()));
                    }
                    lease.took(limiter, "app-rpm:" + quota.key(), 1, quota.requestsPerMinute(), WINDOW);
                    return Mono.empty();
                })
                .then();

        Mono<Void> tokens = quota.tokensPerMinute() <= 0 ? Mono.empty()
                : limiter.tryAcquire("app-tpm:" + quota.key(), estimatedTokens, quota.tokensPerMinute(),
                        WINDOW, RateLimitDecision.SCOPE_APPLICATION)
                .flatMap(decision -> {
                    if (!decision.allowed()) {
                        return Mono.error(new QuotaExceededException(quota.key(),
                                quota.tokensPerMinute(), decision.retryAfter()));
                    }
                    lease.reserved(limiter, "app-tpm:" + quota.key(), estimatedTokens,
                            quota.tokensPerMinute(), WINDOW);
                    return Mono.empty();
                })
                .then();

        return requests.then(tokens);
    }

    private Mono<Void> acquireProviderRpm(LimitSpec deployment, RateLimitLease.Builder lease) {
        if (deployment.requestsPerMinute() <= 0) {
            return Mono.empty();
        }
        String key = "rpm:" + deployment.key();
        return limiter.tryAcquire(key, 1, deployment.requestsPerMinute(),
                        WINDOW, RateLimitDecision.SCOPE_RPM)
                .flatMap(decision -> {
                    if (!decision.allowed()) {
                        return Mono.error(new ProviderRateLimitedException(RateLimitDecision.SCOPE_RPM,
                                "deployment '" + deployment.key() + "' is at its request ceiling of "
                                        + deployment.requestsPerMinute() + "/min",
                                decision.retryAfter()));
                    }
                    // Recorded so that a refusal at the token stage below gives this
                    // back, rather than silently consuming request budget on an
                    // attempt that never reached a provider.
                    lease.took(limiter, key, 1, deployment.requestsPerMinute(), WINDOW);
                    return Mono.empty();
                })
                .then();
    }

    private Mono<Void> acquireProviderTpm(LimitSpec deployment, long estimatedTokens,
                                          RateLimitLease.Builder lease) {
        if (deployment.tokensPerMinute() <= 0) {
            return Mono.empty();
        }
        String key = "tpm:" + deployment.key();
        return limiter.tryAcquire(key, estimatedTokens, deployment.tokensPerMinute(),
                        WINDOW, RateLimitDecision.SCOPE_TPM)
                .flatMap(decision -> {
                    if (!decision.allowed()) {
                        return Mono.error(new ProviderRateLimitedException(RateLimitDecision.SCOPE_TPM,
                                "deployment '" + deployment.key() + "' is at its token ceiling of "
                                        + deployment.tokensPerMinute() + "/min",
                                decision.retryAfter()));
                    }
                    lease.reserved(limiter, key, estimatedTokens, deployment.tokensPerMinute(), WINDOW);
                    return Mono.empty();
                })
                .then();
    }

    /** In-flight requests against a deployment, for metrics and the operations endpoint. */
    public int inFlight(LimitSpec deployment) {
        return concurrencyLimiter.inFlight(deployment.key(), deployment.maxConcurrent());
    }
}
