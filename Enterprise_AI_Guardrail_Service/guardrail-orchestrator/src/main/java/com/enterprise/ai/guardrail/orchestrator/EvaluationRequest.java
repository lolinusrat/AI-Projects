package com.enterprise.ai.guardrail.orchestrator;

import com.enterprise.ai.guardrail.common.context.EvaluationPayload;
import com.enterprise.ai.guardrail.common.context.RequestIdentity;
import com.enterprise.ai.guardrail.common.decision.Phase;
import java.util.List;
import java.util.Objects;

/**
 * What the Runtime Service is asking this service to evaluate.
 *
 * <p>The orchestrator's input, deliberately separate from any HTTP shape. The
 * transport records live in {@code guardrail-api} and are translated into this at
 * the edge, which is what keeps the orchestrator testable without a web layer and
 * lets the service serve more than one wire protocol — as it must, since the
 * deployed Runtime Service speaks an older one.
 *
 * @param identity      who is asking
 * @param phase         which side of inference
 * @param profileId     the guardrail profile to evaluate under
 * @param payload       the text
 * @param requestedChecks the checks the caller believes apply; diagnostic only
 */
public record EvaluationRequest(
        RequestIdentity identity,
        Phase phase,
        String profileId,
        EvaluationPayload payload,
        List<String> requestedChecks) {

    public EvaluationRequest {
        Objects.requireNonNull(identity, "identity");
        Objects.requireNonNull(phase, "phase");
        Objects.requireNonNull(payload, "payload");
        requestedChecks = requestedChecks == null ? List.of() : List.copyOf(requestedChecks);
    }

    /**
     * The checks the caller listed, which do <strong>not</strong> decide what runs.
     *
     * <h2>Why the caller does not get a vote</h2>
     *
     * <p>The Runtime Service sends this list from its own copy of the published
     * policy, and in steady state it matches what this service resolved. The
     * interesting question is what to do when it does not — which happens whenever
     * one of the two is holding an older configuration snapshot.
     *
     * <p>Neither obvious answer survives scrutiny. Taking the <em>union</em> would
     * run checks the Control Plane did not approve for this use case. Taking the
     * <em>intersection</em> is worse: it lets a caller with a stale snapshot
     * silently switch off a check that was approved and published — an attacker
     * who can influence this field, or simply a Runtime Service that missed a
     * publication, would quietly weaken enforcement while every response still
     * reported success.
     *
     * <p>So the resolved profile is authoritative and this list is diagnostic. A
     * disagreement is logged as a configuration-drift signal, because it means two
     * services are enforcing different versions of the same policy and somebody
     * should know. Deciding what runs is not something a caller may do — that is
     * the whole reason policy is published rather than passed.
     *
     * @see GuardrailOrchestrator
     */
    public List<String> requestedChecks() {
        return requestedChecks;
    }

    /** Whether the caller stated an opinion at all. */
    public boolean statedChecks() {
        return !requestedChecks.isEmpty();
    }
}
