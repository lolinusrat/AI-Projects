package com.enterprise.gateway.ratelimit;

import java.time.Duration;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import reactor.core.publisher.Mono;

/**
 * Cluster-wide token bucket, evaluated atomically in Redis.
 *
 * <p>The read-compute-write of a token bucket is a race unless it happens
 * inside one atomic step. Doing it in Java over three Redis round trips lets
 * two replicas both observe a bucket with one token left and both spend it,
 * which under load is not a rare edge case — it is the steady state, and it is
 * how a gateway that "has" rate limiting still gets 429s from its vendor. The
 * whole decision therefore runs as a Lua script.
 *
 * <h2>Failing open</h2>
 *
 * <p>When Redis is unreachable the limiter <strong>allows</strong> the request
 * and logs. That is the deliberate choice, and it is the opposite of what a
 * limiter protecting a database should do. The consequence of failing open is
 * that a vendor may return some 429s, which the gateway already handles as a
 * first-class, retryable, fail-over-able condition. The consequence of failing
 * closed is that a Redis outage takes down every AI feature in the
 * organisation, to protect a quota the vendor is perfectly capable of enforcing
 * itself. The second failure is far worse than the first.
 */
public class RedisTokenBucketLimiter implements RateLimiter {

    private static final Logger log = LoggerFactory.getLogger(RedisTokenBucketLimiter.class);

    /** Idle buckets expire after this multiple of their window, so dormant keys do not accumulate. */
    private static final int TTL_WINDOW_MULTIPLE = 3;

    private final ReactiveStringRedisTemplate redis;
    private final RedisScript<List> script;
    private final String keyPrefix;

    public RedisTokenBucketLimiter(ReactiveStringRedisTemplate redis) {
        this(redis, "gw:rl:");
    }

    @SuppressWarnings("unchecked")
    public RedisTokenBucketLimiter(ReactiveStringRedisTemplate redis, String keyPrefix) {
        this.redis = redis;
        this.keyPrefix = keyPrefix;
        DefaultRedisScript<List> loaded = new DefaultRedisScript<>();
        loaded.setLocation(new ClassPathResource("scripts/token-bucket.lua"));
        loaded.setResultType(List.class);
        this.script = loaded;
    }

    @Override
    public Mono<RateLimitDecision> tryAcquire(String key, long cost, long capacity,
                                              Duration window, String scope) {
        if (capacity <= 0) {
            return Mono.just(RateLimitDecision.unlimited(scope));
        }
        double refillPerMs = (double) capacity / window.toMillis();
        long ttlMs = window.toMillis() * TTL_WINDOW_MULTIPLE;

        List<String> args = List.of(
                Long.toString(capacity),
                Double.toString(refillPerMs),
                Long.toString(System.currentTimeMillis()),
                // Passed through unclamped: a negative cost is the refund path.
                Long.toString(cost),
                Long.toString(ttlMs));

        return redis.execute(script, List.of(keyPrefix + key), args)
                .next()
                .map(result -> toDecision(result, scope, capacity))
                .onErrorResume(error -> {
                    log.warn("rate limiter unavailable for scope {}; allowing the request "
                            + "and relying on the provider's own limit ({})", scope, error.toString());
                    return Mono.just(RateLimitDecision.allowed(scope, capacity));
                });
    }

    @Override
    public Mono<Void> refund(String key, long tokens, long capacity, Duration window) {
        if (tokens <= 0 || capacity <= 0) {
            return Mono.empty();
        }
        // A refund is an acquisition of negative cost: the script clamps the
        // result at capacity, so a refund can never inflate a bucket past its size.
        return tryAcquire(key, -tokens, capacity, window, "refund")
                .onErrorResume(error -> {
                    log.debug("could not refund {} tokens to {}: {}", tokens, key, error.toString());
                    return Mono.empty();
                })
                .then();
    }

    private RateLimitDecision toDecision(List<?> result, String scope, long capacity) {
        if (result == null || result.size() < 2) {
            return RateLimitDecision.allowed(scope, capacity);
        }
        long allowed = ((Number) result.get(0)).longValue();
        long retryAfterMs = ((Number) result.get(1)).longValue();

        if (allowed == 1) {
            return RateLimitDecision.allowed(scope, capacity);
        }
        // -1 means the request is larger than the bucket and waiting cannot help.
        Duration retryAfter = retryAfterMs < 0 ? null : Duration.ofMillis(retryAfterMs);
        return RateLimitDecision.denied(scope, retryAfter, capacity);
    }
}
