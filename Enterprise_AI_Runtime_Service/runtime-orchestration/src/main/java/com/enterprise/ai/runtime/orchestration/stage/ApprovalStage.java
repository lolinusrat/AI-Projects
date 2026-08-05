package com.enterprise.ai.runtime.orchestration.stage;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.ApprovalRequiredException;
import com.enterprise.ai.runtime.common.spi.ApprovalCoordinator;
import com.enterprise.ai.runtime.common.spi.RuntimeEventPublisher;
import com.enterprise.ai.runtime.orchestration.ExecutionStage;
import java.util.Map;
import reactor.core.publisher.Mono;

/**
 * Obtains human approval when policy requires it.
 *
 * <p>Last in the pipeline, deliberately. A reviewer should only ever be asked
 * about a request that would otherwise have executed — one whose prompt
 * resolved, whose guardrails passed and whose budget allowed it. Asking earlier
 * means reviewers spend their attention approving requests that were going to be
 * refused anyway, which is the fastest way to train them to click approve
 * without reading.
 */
public class ApprovalStage implements ExecutionStage {

    private final ApprovalCoordinator coordinator;
    private final RuntimeEventPublisher events;

    public ApprovalStage(ApprovalCoordinator coordinator, RuntimeEventPublisher events) {
        this.coordinator = coordinator;
        this.events = events;
    }

    @Override
    public String name() {
        return "approval";
    }

    @Override
    public int order() {
        return ORDER_APPROVAL;
    }

    @Override
    public boolean appliesTo(ExecutionContext context) {
        return !context.isShortCircuited();
    }

    @Override
    public Mono<Void> execute(ExecutionContext context) {
        return coordinator.coordinate(context).flatMap(decision -> {
            if (decision.approvalId() != null) {
                context.approvalId(decision.approvalId());
                context.putMetadata("approval.id", decision.approvalId());
            }
            context.putMetadata("approval.status", decision.status().name());

            if (decision.permitsExecution()) {
                return Mono.empty();
            }
            return publish(context, decision).then(Mono.error(toException(decision)));
        });
    }

    private ApprovalRequiredException toException(ApprovalCoordinator.ApprovalDecision decision) {
        return switch (decision.status()) {
            case REJECTED -> ApprovalRequiredException.rejected(decision.approvalId(), decision.reason());
            case TIMED_OUT -> ApprovalRequiredException.timedOut(decision.approvalId());
            default -> ApprovalRequiredException.pending(decision.approvalId(), decision.reason());
        };
    }

    private Mono<Void> publish(ExecutionContext context, ApprovalCoordinator.ApprovalDecision decision) {
        return events.publish(new RuntimeEventPublisher.RuntimeEvent(
                RuntimeEventPublisher.RuntimeEvent.APPROVAL_REQUESTED,
                context.requestId(), context.tenant(), context.clock().instant(),
                Map.of(
                        "approvalId", String.valueOf(decision.approvalId()),
                        "status", decision.status().name(),
                        "application", context.application(),
                        "useCase", context.useCase())));
    }
}
