package com.enterprise.ai.api.exception;

import java.time.Duration;

/** The caller exceeded its request quota for the current window. */
public class RateLimitExceededException extends EnterpriseAIException {

    private final String scope;
    private final Duration retryAfter;

    public RateLimitExceededException(String scope, Duration retryAfter) {
        super("rate limit exceeded for scope '" + scope + "'; retry after " + retryAfter.toSeconds() + "s");
        this.scope = scope;
        this.retryAfter = retryAfter;
    }

    public String scope() {
        return scope;
    }

    public Duration retryAfter() {
        return retryAfter;
    }
}
