package com.enterprise.ai.runtime.common.exception;

import java.util.Map;

/**
 * Retrieval failed.
 *
 * <p>Whether this should reach the caller at all is a policy question the
 * retrieval stage answers, not this class. For a grounded, citation-required use
 * case, answering without the corpus is worse than not answering — a confident
 * ungrounded answer is the failure mode retrieval exists to prevent. For a
 * best-effort assistant, degrading to an unaugmented answer is right.
 */
public class RetrievalException extends RuntimeServiceException {

    private final boolean retryable;

    public RetrievalException(String strategy, String message, boolean retryable, Throwable cause) {
        super(ErrorType.RETRIEVAL_ERROR, "retrieval failed via " + strategy + ": " + message,
                Map.of("strategy", strategy, "retryable", retryable), cause);
        this.retryable = retryable;
    }

    @Override
    public boolean retryable() {
        return retryable;
    }
}
