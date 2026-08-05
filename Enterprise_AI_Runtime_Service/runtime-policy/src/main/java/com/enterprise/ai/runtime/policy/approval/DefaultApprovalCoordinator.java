package com.enterprise.ai.runtime.policy.approval;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.policy.ApprovalPolicy;
import com.enterprise.ai.runtime.common.spi.ApprovalCoordinator;
import reactor.core.publisher.Mono;

/**
 * Decides whether a human must approve, and what to do while waiting.
 *
 * <p>The three modes are genuinely different operational shapes, not settings on
 * a dial:
 *
 * <ul>
 *   <li>{@code AUTOMATIC} — policy approves, unless a cost threshold or a
 *       flagged use case fires. The normal path; no human is involved.</li>
 *   <li>{@code MANUAL} — the caller waits, up to the policy's timeout. Workable
 *       only when review takes seconds, which in practice means an on-call
 *       reviewer watching a queue.</li>
 *   <li>{@code DEFERRED} — the request is registered and the caller is handed an
 *       approval id immediately. The only shape that survives review latency
 *       measured in minutes, because no HTTP client will hold a connection that
 *       long and no thread pool should be asked to.</li>
 * </ul>
 *
 * <p>A caller may always ask for more scrutiny than policy requires, and never
 * for less — {@code approval.required} on the request can add a review but has
 * no way to remove one.
 */
public class DefaultApprovalCoordinator implements ApprovalCoordinator {

    private final ApprovalGateway gateway;

    public DefaultApprovalCoordinator(ApprovalGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public Mono<ApprovalDecision> coordinate(ExecutionContext context) {
        ApprovalPolicy policy = context.requirePolicies().approval();
        boolean callerRequested = context.invocation().approval().required();

        boolean required = policy.requiresApproval(context.useCase(),
                context.preflightCostEstimate().orElse(null), callerRequested);
        if (!required) {
            return Mono.just(ApprovalDecision.notRequired());
        }

        String reason = context.invocation().approval().reason();
        return gateway.register(context, reason == null ? defaultReason(context, policy) : reason)
                .doOnNext(context::approvalId)
                .flatMap(approvalId -> switch (policy.mode()) {
                    // A threshold or a caller flag fired inside AUTOMATIC mode. There
                    // is no reviewer queue configured for it, so the honest answer is
                    // to hand back an id rather than wait for a decision nobody will
                    // make.
                    case AUTOMATIC, DEFERRED -> Mono.just(ApprovalDecision.pending(approvalId));
                    case MANUAL -> gateway.awaitDecision(approvalId, policy.waitTimeout());
                });
    }

    private String defaultReason(ExecutionContext context, ApprovalPolicy policy) {
        if (policy.triggerUseCases().contains(context.useCase())) {
            return "use case '" + context.useCase() + "' requires review";
        }
        if (policy.costThreshold() != null) {
            return "estimated cost exceeds the review threshold of " + policy.costThreshold();
        }
        return "policy requires review for " + context.application() + "/" + context.useCase();
    }
}
