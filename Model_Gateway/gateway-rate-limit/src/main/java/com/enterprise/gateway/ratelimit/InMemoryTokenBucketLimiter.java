package com.enterprise.gateway.ratelimit;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import reactor.core.publisher.Mono;

/**
 * Process-local token bucket, with the same semantics as the Redis one.
 *
 * <p>Exists so the gateway runs, and the tests run, without Redis. It is
 * <strong>not</strong> a production substitute: with <em>n</em> replicas the
 * effective ceiling is <em>n</em> times the configured one, which is precisely
 * the failure the distributed limiter exists to prevent. The application logs a
 * warning at startup if this is active outside development.
 *
 * <p>State is a {@link ConcurrentHashMap} of buckets mutated under each
 * bucket's own monitor. Locking per bucket rather than globally matters
 * because every request touches a limiter, and a single lock would serialise
 * the entire gateway on it.
 */
public class InMemoryTokenBucketLimiter implements RateLimiter {

    private final ConcurrentHashMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Override
    public Mono<RateLimitDecision> tryAcquire(String key, long cost, long capacity,
                                              Duration window, String scope) {
        if (capacity <= 0) {
            return Mono.just(RateLimitDecision.unlimited(scope));
        }
        return Mono.fromSupplier(() -> {
            Bucket bucket = buckets.computeIfAbsent(key, k -> new Bucket(capacity));
            return bucket.tryAcquire(cost, capacity, window, scope);
        });
    }

    @Override
    public Mono<Void> refund(String key, long tokens, long capacity, Duration window) {
        if (tokens <= 0 || capacity <= 0) {
            return Mono.empty();
        }
        return tryAcquire(key, -tokens, capacity, window, "refund").then();
    }

    /** Drops all state. For tests that need isolation between cases. */
    public void reset() {
        buckets.clear();
    }

    private static final class Bucket {

        private double tokens;
        private long timestamp = System.currentTimeMillis();

        private Bucket(long capacity) {
            this.tokens = capacity;
        }

        private synchronized RateLimitDecision tryAcquire(long cost, long capacity,
                                                          Duration window, String scope) {
            long now = System.currentTimeMillis();
            double refillPerMs = (double) capacity / window.toMillis();
            long elapsed = Math.max(0, now - timestamp);
            tokens = Math.min(capacity, tokens + elapsed * refillPerMs);
            timestamp = now;

            if (cost < 0) {
                tokens = Math.min(capacity, tokens - cost);
                return RateLimitDecision.allowed(scope, capacity);
            }
            if (cost > capacity) {
                return RateLimitDecision.denied(scope, null, capacity);
            }
            if (tokens < cost) {
                long waitMs = (long) Math.ceil((cost - tokens) / refillPerMs);
                return RateLimitDecision.denied(scope, Duration.ofMillis(waitMs), capacity);
            }
            tokens -= cost;
            return RateLimitDecision.allowed(scope, capacity);
        }
    }
}
