package com.enterprise.ai.runtime.policy.approval;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.spi.ApprovalCoordinator.ApprovalDecision;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeoutException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

/**
 * An approval workflow held in memory, with a real reactive wait.
 *
 * <p>Waiting is implemented with a {@link Sinks.One} per approval rather than by
 * polling. A reviewer's decision completes the waiting {@code Mono} immediately,
 * and while nothing has been decided the request occupies no thread at all — it
 * is a suspended subscription. Polling would burn a scheduled task per pending
 * approval and still add latency between the click and the response.
 *
 * <p>Single-instance only, and for the same reason as the in-memory budget
 * ledger: a decision recorded on one instance is invisible to the instance
 * holding the waiting request. A real deployment points this at the workflow
 * system that already owns approvals in the organisation.
 */
public class InMemoryApprovalGateway implements ApprovalGateway {

    private static final Logger log = LoggerFactory.getLogger(InMemoryApprovalGateway.class);

    private final Map<String, Pending> pending = new ConcurrentHashMap<>();
    private final Map<String, ApprovalDecision> decided = new ConcurrentHashMap<>();

    @Override
    public Mono<String> register(ExecutionContext context, String reason) {
        return Mono.fromSupplier(() -> {
            String approvalId = "apr-" + UUID.randomUUID();
            pending.put(approvalId, new Pending(
                    new PendingApproval(approvalId, context.requestId(), context.application(),
                            context.useCase(), context.tenant(), reason, Instant.now()),
                    Sinks.one()));
            log.info("approval {} registered for request {} ({}/{})",
                    approvalId, context.requestId(), context.application(), context.useCase());
            return approvalId;
        });
    }

    @Override
    public Mono<ApprovalDecision> awaitDecision(String approvalId, Duration timeout) {
        Pending waiting = pending.get(approvalId);
        if (waiting == null) {
            // Already decided, or an id we never issued. Both are answered by
            // whatever the decision map holds.
            return status(approvalId);
        }
        return waiting.sink().asMono()
                .timeout(timeout)
                .onErrorResume(TimeoutException.class, failure -> {
                    // Leave it pending: the reviewer may still decide, and the
                    // caller can resume with the same id rather than starting over.
                    log.info("approval {} was not decided within {}", approvalId, timeout);
                    return Mono.just(ApprovalDecision.timedOut(approvalId));
                });
    }

    @Override
    public Mono<ApprovalDecision> status(String approvalId) {
        return Mono.fromSupplier(() -> {
            ApprovalDecision decision = decided.get(approvalId);
            if (decision != null) {
                return decision;
            }
            return pending.containsKey(approvalId) ? ApprovalDecision.pending(approvalId) : null;
        });
    }

    @Override
    public boolean decide(String approvalId, boolean approved, String approver, String reason) {
        Pending waiting = pending.remove(approvalId);
        if (waiting == null) {
            return false;
        }
        ApprovalDecision decision = approved
                ? ApprovalDecision.approved(approvalId, approver)
                : ApprovalDecision.rejected(approvalId, approver, reason);
        decided.put(approvalId, decision);
        // tryEmitValue rather than emitValue: the waiting subscriber may have
        // timed out and gone away, and a reviewer clicking approve on a request
        // nobody is waiting for is normal, not an error to propagate.
        waiting.sink().tryEmitValue(decision);
        log.info("approval {} {} by {}", approvalId, approved ? "approved" : "rejected", approver);
        return true;
    }

    @Override
    public List<PendingApproval> pending() {
        List<PendingApproval> snapshot = new ArrayList<>(pending.size());
        pending.values().forEach(waiting -> snapshot.add(waiting.request()));
        snapshot.sort(Comparator.comparing(PendingApproval::requestedAt));
        return List.copyOf(snapshot);
    }

    private record Pending(PendingApproval request, Sinks.One<ApprovalDecision> sink) {
    }
}
