package com.enterprise.ai.runtime.common.exception;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Execution stopped because a human decision is outstanding, or because a human
 * declined.
 *
 * <p>Pending and rejected are the same Java type but different wire types, so
 * the SDK can raise one exception class carrying a {@code rejected} flag. That
 * matches how callers actually behave: both mean "you did not get an answer",
 * but only one of them is worth retrying later with the same approval id.
 */
public class ApprovalRequiredException extends RuntimeServiceException {

    private final String approvalId;
    private final boolean rejected;

    private ApprovalRequiredException(String errorType, String message, String approvalId,
                                      boolean rejected, Map<String, Object> details) {
        super(errorType, message, details);
        this.approvalId = approvalId;
        this.rejected = rejected;
    }

    /** A reviewer has not yet decided; the caller may resume with {@code approvalId}. */
    public static ApprovalRequiredException pending(String approvalId, String reason) {
        return new ApprovalRequiredException(ErrorType.APPROVAL_REQUIRED,
                "approval " + approvalId + " is pending review", approvalId, false,
                details(approvalId, reason, "pending"));
    }

    /** A reviewer declined; resuming will not help. */
    public static ApprovalRequiredException rejected(String approvalId, String reason) {
        return new ApprovalRequiredException(ErrorType.APPROVAL_REJECTED,
                "approval " + approvalId + " was rejected", approvalId, true,
                details(approvalId, reason, "rejected"));
    }

    /** A reviewer did not decide within the policy's wait timeout. */
    public static ApprovalRequiredException timedOut(String approvalId) {
        return new ApprovalRequiredException(ErrorType.APPROVAL_REQUIRED,
                "approval " + approvalId + " was not decided before the policy timeout", approvalId, false,
                details(approvalId, "no reviewer decided within the configured wait", "timed_out"));
    }

    public String approvalId() {
        return approvalId;
    }

    public boolean rejected() {
        return rejected;
    }

    private static Map<String, Object> details(String approvalId, String reason, String status) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("approvalId", approvalId);
        details.put("status", status);
        if (reason != null && !reason.isBlank()) {
            details.put("reason", reason);
        }
        return details;
    }
}
