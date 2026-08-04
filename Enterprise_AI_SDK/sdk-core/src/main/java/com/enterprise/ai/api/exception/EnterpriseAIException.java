package com.enterprise.ai.api.exception;

/**
 * Base type for every failure surfaced by the SDK.
 *
 * <p>Application code can catch this one type rather than the union of
 * provider-specific SDK exceptions it would otherwise have to handle.
 */
public class EnterpriseAIException extends RuntimeException {

    public EnterpriseAIException(String message) {
        super(message);
    }

    public EnterpriseAIException(String message, Throwable cause) {
        super(message, cause);
    }
}
