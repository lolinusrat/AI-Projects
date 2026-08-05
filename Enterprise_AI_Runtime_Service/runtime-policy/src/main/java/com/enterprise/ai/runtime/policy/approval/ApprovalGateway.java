package com.enterprise.ai.runtime.policy.approval;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.spi.ApprovalCoordinator.ApprovalDecision;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import reactor.core.publisher.Mono;

/**
 * The workflow a request is registered with when a human must decide.
 *
 * <p>Split from {@link com.enterprise.ai.runtime.common.spi.ApprovalCoordinator}
 * because the two answer different questions. The coordinator decides
 * <em>whether</em> approval is needed and what to do while waiting — policy. The
 * gateway is <em>where the decision lives</em>, which in a real enterprise is a
 * ticketing system, a chat approval flow or an existing workflow engine, none of
 * which this service should know about.
 */
public interface ApprovalGateway {

    /**
     * Registers a request for review.
     *
     * @param context the request in flight
     * @param reason  justification shown to the reviewer
     * @return the approval id
     */
    Mono<String> register(ExecutionContext context, String reason);

    /**
     * Waits for a decision.
     *
     * @param approvalId the id returned by {@link #register}
     * @param timeout    how long to wait before giving up
     * @return the decision, or {@link ApprovalDecision#timedOut} if nobody decided
     */
    Mono<ApprovalDecision> awaitDecision(String approvalId, Duration timeout);

    /**
     * Reads the current decision without waiting.
     *
     * @param approvalId the id
     * @return the decision, or empty if the id is unknown
     */
    Mono<ApprovalDecision> status(String approvalId);

    /**
     * Records a reviewer's decision.
     *
     * @param approvalId the id
     * @param approved   whether it was approved
     * @param approver   who decided — recorded for audit, never optional in practice
     * @param reason     justification
     * @return false if the id is unknown or was already decided
     */
    boolean decide(String approvalId, boolean approved, String approver, String reason);

    /** Everything still awaiting review, for an operator console. */
    List<PendingApproval> pending();

    /**
     * A request awaiting review.
     *
     * @param approvalId  the id
     * @param requestId   the runtime request it belongs to
     * @param application who is asking
     * @param useCase     what for
     * @param tenant      who is charged
     * @param reason      the justification supplied
     * @param requestedAt when it was registered
     */
    record PendingApproval(
            String approvalId,
            String requestId,
            String application,
            String useCase,
            String tenant,
            String reason,
            Instant requestedAt) {
    }

    /** Convenience for callers that want the decision only if one has been made. */
    default Mono<Optional<ApprovalDecision>> decided(String approvalId) {
        return status(approvalId).map(Optional::of).defaultIfEmpty(Optional.empty());
    }
}
