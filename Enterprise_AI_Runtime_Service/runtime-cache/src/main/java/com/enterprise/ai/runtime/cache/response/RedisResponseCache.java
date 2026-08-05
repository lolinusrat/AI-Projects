package com.enterprise.ai.runtime.cache.response;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.model.ChatOutcome;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import com.enterprise.ai.runtime.common.spi.ResponseCache;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.ReactiveStringRedisTemplate;
import reactor.core.publisher.Mono;

/**
 * Fleet-wide response cache backed by Redis.
 *
 * <p>Worth its network hop only when the workload has a long tail of expensive
 * repeats that no single instance would see twice — a support assistant answering
 * the same policy question for thousands of users, say. For a workload whose hot
 * set is small, {@link CaffeineResponseCache} gets the same hit rate without
 * putting a second service in the request path.
 *
 * <p>Every failure mode here degrades to a miss. Redis being unreachable must
 * cost latency and money, never correctness or availability: a cache that can
 * fail a request is strictly worse than no cache, because it adds a dependency
 * without adding a guarantee.
 */
public class RedisResponseCache implements ResponseCache {

    private static final Logger log = LoggerFactory.getLogger(RedisResponseCache.class);

    private final ReactiveStringRedisTemplate redis;
    private final ObjectMapper objectMapper;
    private final ResponseCacheKeyFactory keyFactory;
    private final Duration operationTimeout;

    public RedisResponseCache(ReactiveStringRedisTemplate redis, ObjectMapper objectMapper,
                              ResponseCacheKeyFactory keyFactory, Duration operationTimeout) {
        this.redis = redis;
        this.objectMapper = objectMapper;
        this.keyFactory = keyFactory;
        this.operationTimeout = operationTimeout;
    }

    @Override
    public Mono<ChatOutcome> lookup(ExecutionContext context) {
        RuntimePolicies.CachePolicy policy = context.requirePolicies().cache();
        if (!policy.enabled() || context.invocation().cacheOptOut()) {
            return Mono.empty();
        }
        return redis.opsForValue().get(keyFactory.key(context))
                // A slow cache is a miss. Waiting on Redis for longer than the
                // saving is worth defeats the purpose of consulting it.
                .timeout(operationTimeout)
                .map(this::deserialise)
                .doOnNext(hit -> context.putMetadata("cache", "hit"))
                .onErrorResume(failure -> {
                    log.debug("response cache lookup failed for request {}, treating as a miss: {}",
                            context.requestId(), failure.toString());
                    return Mono.empty();
                });
    }

    @Override
    public Mono<Void> store(ExecutionContext context, ChatOutcome outcome) {
        RuntimePolicies.CachePolicy policy = context.requirePolicies().cache();
        if (!policy.enabled() || context.invocation().cacheOptOut() || outcome.cached()) {
            return Mono.empty();
        }
        if (context.isStreaming() && !policy.cacheStreamedResponses()) {
            return Mono.empty();
        }
        return Mono.fromCallable(() -> objectMapper.writeValueAsString(outcome))
                .flatMap(payload -> redis.opsForValue()
                        .set(keyFactory.key(context), payload, policy.ttl()))
                .timeout(operationTimeout)
                .onErrorResume(failure -> {
                    log.warn("could not store response in the cache for request {}: {}",
                            context.requestId(), failure.toString());
                    return Mono.empty();
                })
                .then();
    }

    @Override
    public String key(ExecutionContext context) {
        return keyFactory.key(context);
    }

    private ChatOutcome deserialise(String payload) {
        try {
            return objectMapper.readValue(payload, ChatOutcome.class);
        } catch (Exception e) {
            // An entry written by an older version of this service is not an
            // error; it is a miss, and the next write replaces it.
            throw new IllegalStateException("unreadable cache entry", e);
        }
    }
}
