package com.enterprise.gateway.provider.catalog;

/**
 * The gateway's own throughput budget for one deployment.
 *
 * <p>Set at or slightly below what the vendor account actually allows. Holding
 * the limit here rather than letting the vendor enforce it is what turns a
 * capacity problem into a routing decision: the gateway knows it is at the
 * ceiling and can fail over <em>before</em> spending a round trip to be told
 * 429, and can shed load from a batch application without touching an
 * interactive one sharing the same account.
 *
 * <p>Zero on any field means unlimited, which is the correct default for a
 * self-hosted deployment where the only real limit is the GPU.
 *
 * @param requestsPerMinute vendor RPM budget, 0 for unlimited
 * @param tokensPerMinute   vendor TPM budget, 0 for unlimited
 * @param maxConcurrent     simultaneous in-flight requests, 0 for unlimited
 */
public record RateLimits(int requestsPerMinute, int tokensPerMinute, int maxConcurrent) {

    public static final RateLimits UNLIMITED = new RateLimits(0, 0, 0);

    public RateLimits {
        if (requestsPerMinute < 0 || tokensPerMinute < 0 || maxConcurrent < 0) {
            throw new IllegalArgumentException("rate limits must not be negative");
        }
    }

    public boolean hasRequestLimit() {
        return requestsPerMinute > 0;
    }

    public boolean hasTokenLimit() {
        return tokensPerMinute > 0;
    }

    public boolean hasConcurrencyLimit() {
        return maxConcurrent > 0;
    }
}
