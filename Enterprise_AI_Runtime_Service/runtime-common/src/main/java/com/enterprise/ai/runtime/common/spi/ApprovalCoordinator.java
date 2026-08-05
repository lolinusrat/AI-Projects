package com.enterprise.ai.runtime.common.spi;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import java.time.Instant;
import reactor.core.publisher.Mono;

/**
 * Coordinates the human-in-the-loop pause, when policy requires one.
 *
 * <p>The hard part is not asking for approval; it is not holding a request
 * thread while a person reads their email. Under the reactive model the wait
 * costs no thread, but it still costs a socket and a client-side timeout, which
 * is why {@link ApprovalStatus#DEFERRED} exists: past a certain review latency
 * the only workable answer is to hand the caller an approval id and let them
 * come back.
 */
@FunctionalInterface
public interface ApprovalCoordinator {

    /**
     * @param context a request whose policies have been resolved
     * @return the decision; {@link ApprovalDecision#notRequired()} when policy
     *         demands no human involvement
     */
    Mono<ApprovalDecision> coordinate(ExecutionContext context);

    /**
     * The outcome of coordination.
     *
     * @param status     what happened
     * @param approvalId identifier the caller can resume or audit with; null when not required
     * @param approver   who decided, when someone did
     * @param decidedAt  when they decided
     * @param reason     justification recorded with the decision
     */
    record ApprovalDecision(
            ApprovalStatus status,
            String approvalId,
            String approver,
            Instant decidedAt,
            String reason) {

        public static ApprovalDecision notRequired() {
            return new ApprovalDecision(ApprovalStatus.NOT_REQUIRED, null, null, null, null);
        }

        public static ApprovalDecision approved(String approvalId, String approver) {
            return new ApprovalDecision(ApprovalStatus.APPROVED, approvalId, approver, Instant.now(), null);
        }

        public static ApprovalDecision rejected(String approvalId, String approver, String reason) {
            return new ApprovalDecision(ApprovalStatus.REJECTED, approvalId, approver, Instant.now(), reason);
        }

        public static ApprovalDecision pending(String approvalId) {
            return new ApprovalDecision(ApprovalStatus.PENDING, approvalId, null, null, null);
        }

        public static ApprovalDecision timedOut(String approvalId) {
            return new ApprovalDecision(ApprovalStatus.TIMED_OUT, approvalId, null, null,
                    "no reviewer decided within the policy wait timeout");
        }

        /** Whether execution may continue. */
        public boolean permitsExecution() {
            return status == ApprovalStatus.NOT_REQUIRED || status == ApprovalStatus.APPROVED;
        }
    }

    /** What coordination concluded. */
    enum ApprovalStatus {

        /** Policy required no human decision. */
        NOT_REQUIRED,

        /** A human approved, or policy auto-approved within its thresholds. */
        APPROVED,

        /** A human declined. Retrying will not help. */
        REJECTED,

        /** Registered and awaiting review; the caller holds an approval id. */
        PENDING,

        /** Nobody decided within the policy's wait timeout. */
        TIMED_OUT
    }
}
