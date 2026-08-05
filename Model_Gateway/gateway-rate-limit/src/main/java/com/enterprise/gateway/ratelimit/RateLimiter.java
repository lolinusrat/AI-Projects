package com.enterprise.gateway.ratelimit;

import java.time.Duration;
import reactor.core.publisher.Mono;

/**
 * A shared token bucket.
 *
 * <p>Two implementations exist and the difference is operational, not
 * behavioural: {@link RedisTokenBucketLimiter} shares one bucket across every
 * gateway replica, and {@link InMemoryTokenBucketLimiter} does not. The
 * distributed one is correct in production, where the budget being protected
 * belongs to a vendor account rather than to a process; the local one exists so
 * that a developer, and the unit tests, need no Redis.
 */
public interface RateLimiter {

    /**
     * Attempts to take {@code cost} tokens.
     *
     * <p>Never blocks and never queues. A caller that is refused should fail
     * over to another deployment rather than wait — waiting converts a routing
     * problem into latency, and the whole point of holding the vendor's budget
     * locally is to be able to make that choice before spending a round trip.
     *
     * @param key      bucket identity, e.g. {@code rpm:anthropic-prod-us}
     * @param cost     tokens to consume; 1 for a request limiter, an estimate for a token limiter
     * @param capacity bucket size, which is also the burst ceiling
     * @param window   the period over which {@code capacity} refills
     * @param scope    scope name to report on the decision
     */
    Mono<RateLimitDecision> tryAcquire(String key, long cost, long capacity, Duration window, String scope);

    /**
     * Returns tokens to a bucket after an over-estimate.
     *
     * <p>Token limits are charged before a call using an estimate, because the
     * real figure does not exist until the provider replies. Refunding the
     * difference is what stops a consistently conservative estimate from
     * throttling an account well below its actual budget.
     *
     * <p>Best-effort: a failure to refund is logged and swallowed, never
     * propagated. The request it belongs to has already succeeded, and failing
     * it at this point over an accounting adjustment would be absurd.
     */
    Mono<Void> refund(String key, long tokens, long capacity, Duration window);
}
