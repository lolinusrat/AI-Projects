package com.enterprise.ai.runtime.common.exception;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A concurrency or throughput ceiling was reached.
 *
 * <p>Distinct from {@link BudgetExceededException}: a budget says "you may not
 * spend more", a rate limit says "not this fast". The remedy differs — waiting
 * fixes one and never fixes the other — so collapsing them into one error type
 * would leave callers unable to tell whether backing off is pointless.
 */
public class RateLimitExceededException extends RuntimeServiceException {

    private final Duration retryAfter;

    public RateLimitExceededException(String scope, Duration retryAfter) {
        super(ErrorType.RATE_LIMITED,
                "rate limit reached for " + scope,
                details(scope, retryAfter));
        this.retryAfter = retryAfter == null ? Duration.ofSeconds(1) : retryAfter;
    }

    public Duration retryAfter() {
        return retryAfter;
    }

    /**
     * Retryable in the sense that waiting genuinely helps — but the SDK
     * deliberately does not retry it automatically, because the correct backoff
     * is the server's {@code retryAfter}, not the client's schedule.
     */
    @Override
    public boolean retryable() {
        return true;
    }

    private static Map<String, Object> details(String scope, Duration retryAfter) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("scope", scope);
        details.put("retryAfterSeconds", retryAfter == null ? 1L : Math.max(1L, retryAfter.toSeconds()));
        return details;
    }
}
