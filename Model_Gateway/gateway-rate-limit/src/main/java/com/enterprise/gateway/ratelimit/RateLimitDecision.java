package com.enterprise.gateway.ratelimit;

import java.time.Duration;
import org.springframework.lang.Nullable;

/**
 * The outcome of one limiter check.
 *
 * @param allowed    whether the request may proceed
 * @param scope      which limiter decided, for the error message and metrics
 * @param retryAfter how long until the budget would allow it; null when it never would
 * @param limit      the configured ceiling that was applied, for diagnostics
 */
public record RateLimitDecision(boolean allowed, String scope, @Nullable Duration retryAfter, long limit) {

    /** Scope name for a deployment's requests-per-minute budget. */
    public static final String SCOPE_RPM = "provider-rpm";

    /** Scope name for a deployment's tokens-per-minute budget. */
    public static final String SCOPE_TPM = "provider-tpm";

    /** Scope name for a deployment's in-flight request ceiling. */
    public static final String SCOPE_CONCURRENCY = "provider-concurrency";

    /** Scope name for an application's own quota. */
    public static final String SCOPE_APPLICATION = "application-quota";

    public static RateLimitDecision allowed(String scope, long limit) {
        return new RateLimitDecision(true, scope, null, limit);
    }

    public static RateLimitDecision denied(String scope, @Nullable Duration retryAfter, long limit) {
        return new RateLimitDecision(false, scope, retryAfter, limit);
    }

    /** Convenience for a limiter that is configured off. */
    public static RateLimitDecision unlimited(String scope) {
        return new RateLimitDecision(true, scope, null, 0);
    }

    public boolean denied() {
        return !allowed;
    }
}
