package com.enterprise.gateway.ratelimit;

/**
 * The ceilings applied to one bucket identity.
 *
 * <p>Kept as a plain record in this module rather than reusing the catalog's
 * type, so the limiter has no dependency on the provider or routing layers.
 * The caller translates a deployment into one of these; the limiter never
 * learns what a provider is.
 *
 * @param key               bucket identity, usually a deployment or quota scope
 * @param requestsPerMinute RPM ceiling, 0 for unlimited
 * @param tokensPerMinute   TPM ceiling, 0 for unlimited
 * @param maxConcurrent     in-flight ceiling per gateway instance, 0 for unlimited
 */
public record LimitSpec(String key, int requestsPerMinute, int tokensPerMinute, int maxConcurrent) {

    public static LimitSpec unlimited(String key) {
        return new LimitSpec(key, 0, 0, 0);
    }

    public boolean hasAnyLimit() {
        return requestsPerMinute > 0 || tokensPerMinute > 0 || maxConcurrent > 0;
    }
}
