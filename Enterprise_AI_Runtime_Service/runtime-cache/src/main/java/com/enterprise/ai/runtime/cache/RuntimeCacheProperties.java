package com.enterprise.ai.runtime.cache;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration for the runtime's caches.
 *
 * <p>Note the split: {@code enabled} here is an <em>infrastructure</em> switch —
 * whether a cache exists at all — while whether a given request may be cached,
 * and for how long, is a control-plane policy decision carried on
 * {@link com.enterprise.ai.runtime.common.policy.RuntimePolicies.CachePolicy}.
 * An operator turning this off disables caching everywhere; a policy author
 * decides which use cases are safe to cache in the first place.
 */
@ConfigurationProperties(prefix = "runtime.cache")
public class RuntimeCacheProperties {

    /** Which response cache to use. */
    public enum Provider {

        /** Process-local. The default; no extra infrastructure. */
        CAFFEINE,

        /** Shared across the fleet. Requires a reachable Redis. */
        REDIS,

        /** No response cache at all. */
        NONE
    }

    private Provider provider = Provider.CAFFEINE;

    /** Maximum entries held by the local cache before eviction. */
    private int maximumEntries = 10_000;

    /**
     * Backstop expiry for the local cache.
     *
     * <p>Per-entry TTL comes from policy; this only bounds how long an entry can
     * survive if a policy is published with an unreasonable one.
     */
    private Duration maximumTtl = Duration.ofHours(1);

    /** How long a Redis operation may take before it is abandoned and treated as a miss. */
    private Duration redisTimeout = Duration.ofMillis(50);

    public Provider getProvider() {
        return provider;
    }

    public void setProvider(Provider provider) {
        this.provider = provider;
    }

    public int getMaximumEntries() {
        return maximumEntries;
    }

    public void setMaximumEntries(int maximumEntries) {
        this.maximumEntries = maximumEntries;
    }

    public Duration getMaximumTtl() {
        return maximumTtl;
    }

    public void setMaximumTtl(Duration maximumTtl) {
        this.maximumTtl = maximumTtl;
    }

    public Duration getRedisTimeout() {
        return redisTimeout;
    }

    public void setRedisTimeout(Duration redisTimeout) {
        this.redisTimeout = redisTimeout;
    }
}
