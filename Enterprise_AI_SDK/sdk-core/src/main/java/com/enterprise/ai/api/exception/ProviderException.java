package com.enterprise.ai.api.exception;

import org.springframework.lang.Nullable;

/**
 * A model provider rejected or failed to answer the request.
 *
 * <p>{@link #retryable()} is what the resilience layer keys off: transport
 * failures, 429s and 5xx responses are retryable and may be failed over to the
 * next model in the profile, while 4xx responses are not.
 */
public class ProviderException extends EnterpriseAIException {

    private final String providerId;
    private final Integer statusCode;
    private final boolean retryable;

    public ProviderException(String providerId, @Nullable Integer statusCode, boolean retryable, String message) {
        this(providerId, statusCode, retryable, message, null);
    }

    public ProviderException(String providerId, @Nullable Integer statusCode, boolean retryable,
                             String message, @Nullable Throwable cause) {
        super("[" + providerId + (statusCode != null ? " status=" + statusCode : "") + "] " + message, cause);
        this.providerId = providerId;
        this.statusCode = statusCode;
        this.retryable = retryable;
    }

    public String providerId() {
        return providerId;
    }

    @Nullable
    public Integer statusCode() {
        return statusCode;
    }

    /** Whether retrying the same call, or failing over to another model, is worth attempting. */
    public boolean retryable() {
        return retryable;
    }
}
