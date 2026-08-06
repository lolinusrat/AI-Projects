package com.enterprise.ai.control.common.wire;

import java.time.Duration;

/**
 * Response caching, as the Runtime Service receives it.
 *
 * <p>Mirrors {@code com.enterprise.ai.runtime.common.policy.RuntimePolicies.CachePolicy}.
 *
 * @param enabled                whether responses may be cached at all
 * @param ttl                    how long an entry stays valid
 * @param cacheStreamedResponses whether streamed responses are cached too
 */
public record RuntimeCachePolicy(boolean enabled, Duration ttl, boolean cacheStreamedResponses) {

    public RuntimeCachePolicy {
        ttl = ttl == null ? Duration.ZERO : ttl;
    }
}
