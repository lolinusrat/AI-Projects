package com.enterprise.ai.api.exception;

/**
 * The request is parked awaiting a human decision.
 *
 * <p>Thrown when a request marked {@code requiresApproval} has no decision yet,
 * or was rejected. The {@link #approvalId()} is the handle a reviewer UI uses to
 * approve or reject; the caller retries the request once a decision exists.
 */
public class ApprovalRequiredException extends EnterpriseAIException {

    private final String approvalId;
    private final boolean rejected;

    public ApprovalRequiredException(String approvalId, boolean rejected, String message) {
        super(message);
        this.approvalId = approvalId;
        this.rejected = rejected;
    }

    public String approvalId() {
        return approvalId;
    }

    /** {@code true} when a reviewer explicitly rejected, {@code false} while still pending. */
    public boolean rejected() {
        return rejected;
    }
}
