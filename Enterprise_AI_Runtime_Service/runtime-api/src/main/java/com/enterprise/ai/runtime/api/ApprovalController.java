package com.enterprise.ai.runtime.api;

import com.enterprise.ai.runtime.policy.approval.ApprovalGateway;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * The reviewer's side of the approval workflow.
 *
 * <p>Present so the human-in-the-loop path is demonstrable end to end rather
 * than described. In a real deployment approvals live in whatever workflow
 * system the organisation already uses, and {@link ApprovalGateway} points at
 * it — this controller is what makes the in-memory gateway usable, and what a
 * test drives to prove a paused request actually resumes.
 *
 * <p>Every decision requires the {@code ai.approve} scope. The one thing this
 * endpoint must never allow is an application approving its own requests, which
 * would make the whole control decorative.
 */
@RestController
@RequestMapping("/v1/approvals")
public class ApprovalController {

    private final ApprovalGateway gateway;

    public ApprovalController(ApprovalGateway gateway) {
        this.gateway = gateway;
    }

    /** Everything awaiting review. */
    @GetMapping(produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('SCOPE_ai.approve')")
    public Mono<List<ApprovalGateway.PendingApproval>> pending() {
        return Mono.fromSupplier(gateway::pending);
    }

    /** The current status of one approval. */
    @GetMapping(path = "/{approvalId}", produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('SCOPE_ai.approve')")
    public Mono<ResponseEntity<Object>> status(@PathVariable String approvalId) {
        return gateway.status(approvalId)
                .<ResponseEntity<Object>>map(ResponseEntity::ok)
                .defaultIfEmpty(ResponseEntity.notFound().build());
    }

    /**
     * Records a decision.
     *
     * <p>Returns 409 when the id is unknown or already decided. Silently accepting
     * a second decision would let a later reviewer overwrite an earlier one with
     * no record that it happened.
     */
    @PostMapping(path = "/{approvalId}/decision",
            consumes = MediaType.APPLICATION_JSON_VALUE,
            produces = MediaType.APPLICATION_JSON_VALUE)
    @PreAuthorize("hasAuthority('SCOPE_ai.approve')")
    public Mono<ResponseEntity<Map<String, Object>>> decide(@PathVariable String approvalId,
                                                            @RequestBody Decision decision) {
        return Mono.fromSupplier(() -> {
            boolean recorded = gateway.decide(approvalId, decision.approved(),
                    decision.approver(), decision.reason());
            if (!recorded) {
                return ResponseEntity.status(HttpStatus.CONFLICT)
                        .body(Map.of("approvalId", approvalId,
                                "error", "unknown or already decided"));
            }
            return ResponseEntity.ok(Map.of(
                    "approvalId", approvalId,
                    "approved", decision.approved(),
                    "approver", decision.approver()));
        });
    }

    /**
     * A reviewer's decision.
     *
     * @param approved whether the request may run
     * @param approver who decided; recorded for audit and never optional in practice
     * @param reason   justification, particularly for a rejection
     */
    public record Decision(boolean approved, String approver, String reason) {
    }
}
