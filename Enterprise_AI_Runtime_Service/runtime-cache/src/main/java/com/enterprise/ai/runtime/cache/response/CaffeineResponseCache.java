package com.enterprise.ai.runtime.cache.response;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.model.ChatOutcome;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import com.enterprise.ai.runtime.common.spi.ResponseCache;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import java.time.Duration;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

/**
 * Process-local response cache.
 *
 * <p>The default, and for many deployments the right one. A distributed cache
 * adds a network hop to every request in order to raise a hit rate that is
 * usually driven by a small set of hot questions each instance sees anyway. Use
 * {@link RedisResponseCache} when the workload has a long tail of expensive
 * repeats worth sharing across the fleet, not by reflex.
 *
 * <p>Entries carry their own expiry rather than relying on Caffeine's uniform
 * TTL, because the TTL is a per-request policy decision: a pricing prompt may be
 * cacheable for thirty seconds while a documentation prompt is cacheable for a
 * day, and they share this cache.
 */
public class CaffeineResponseCache implements ResponseCache {

    private static final Logger log = LoggerFactory.getLogger(CaffeineResponseCache.class);

    private final Cache<String, Entry> cache;
    private final ResponseCacheKeyFactory keyFactory;

    public CaffeineResponseCache(int maximumEntries, Duration maximumTtl, ResponseCacheKeyFactory keyFactory) {
        this.cache = Caffeine.newBuilder()
                .maximumSize(maximumEntries)
                // A backstop only; per-entry expiry below is what actually governs.
                .expireAfterWrite(maximumTtl)
                .recordStats()
                .build();
        this.keyFactory = keyFactory;
    }

    @Override
    public Mono<ChatOutcome> lookup(ExecutionContext context) {
        return Mono.fromSupplier(() -> {
            RuntimePolicies.CachePolicy policy = context.requirePolicies().cache();
            if (!policy.enabled() || context.invocation().cacheOptOut()) {
                return null;
            }
            String key = keyFactory.key(context);
            Entry entry = cache.getIfPresent(key);
            if (entry == null) {
                return null;
            }
            if (entry.isExpired(context.clock().instant())) {
                cache.invalidate(key);
                return null;
            }
            return entry.outcome();
        }).doOnNext(hit -> context.putMetadata("cache", "hit"));
    }

    @Override
    public Mono<Void> store(ExecutionContext context, ChatOutcome outcome) {
        return Mono.fromRunnable(() -> {
            RuntimePolicies.CachePolicy policy = context.requirePolicies().cache();
            if (!policy.enabled() || context.invocation().cacheOptOut() || outcome.cached()) {
                return;
            }
            // Never cache a stream unless policy says so: a partially consumed
            // stream that was cancelled has incomplete text, and storing it would
            // serve a truncated answer to everyone who asks the same question next.
            if (context.isStreaming() && !policy.cacheStreamedResponses()) {
                return;
            }
            cache.put(keyFactory.key(context),
                    new Entry(outcome, context.clock().instant().plus(policy.ttl())));
        }).onErrorResume(failure -> {
            // A cache write must never fail a request that already has its answer.
            log.warn("could not store response for request {}: {}",
                    context.requestId(), failure.toString());
            return Mono.empty();
        }).then();
    }

    @Override
    public String key(ExecutionContext context) {
        return keyFactory.key(context);
    }

    /** Current entry count, for the health endpoint. */
    public long size() {
        return cache.estimatedSize();
    }

    private record Entry(ChatOutcome outcome, Instant expiresAt) {

        boolean isExpired(Instant now) {
            return now.isAfter(expiresAt);
        }
    }
}
