package com.enterprise.ai.guardrail.evidence;

import com.enterprise.ai.guardrail.common.context.RequestIdentity;
import com.enterprise.ai.guardrail.common.result.GuardrailEvaluation;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One evaluation, as it will be stored.
 *
 * <p>Pairs the attribution with the outcome. They are separate objects during
 * execution — deliberately, so that the payload can be handled under different
 * rules from the identity — and the audit trail is the one place they are joined,
 * because a decision with no attribution answers nobody's question.
 *
 * <h2>What is written down, and what is not</h2>
 *
 * <p>Written: who asked, under which policy version, what every detector
 * concluded, where in the text it found it, and what was decided. That is enough
 * to reconstruct and defend the decision months later.
 *
 * <p>Not written: the prompt, the response, or the matched text — unless the
 * profile explicitly enables {@link
 * com.enterprise.ai.guardrail.common.evidence.Evidence.RetentionClass#RAW}. An
 * audit store holding every prompt in the enterprise is a more attractive target
 * than any system it protects, and it would accumulate exactly the personal data
 * and credentials this service exists to catch. Spans and fingerprints preserve
 * the ability to investigate without the store becoming the breach.
 *
 * @param auditId    this record's identifier
 * @param identity   who asked
 * @param evaluation what was decided
 * @param recordedAt when the record was assembled
 */
public record AuditRecord(
        UUID auditId,
        RequestIdentity identity,
        GuardrailEvaluation evaluation,
        Instant recordedAt) {

    public AuditRecord {
        Objects.requireNonNull(identity, "identity");
        Objects.requireNonNull(evaluation, "evaluation");
        auditId = auditId == null ? UUID.randomUUID() : auditId;
        recordedAt = recordedAt == null ? Instant.now() : recordedAt;
    }

    public static AuditRecord of(RequestIdentity identity, GuardrailEvaluation evaluation) {
        return new AuditRecord(UUID.randomUUID(), identity, evaluation, Instant.now());
    }

    /**
     * Whether this record must be durable before the decision is reported.
     *
     * <p>Not every decision needs a synchronous write, and treating them alike
     * would put a database round-trip in front of every allowed request for no
     * benefit — the overwhelming majority of traffic is clean, and losing the
     * record of a clean evaluation in a crash costs nothing anybody will ask about.
     *
     * <p>An enforcement action is different. "Why was my request refused?" is a
     * question that gets asked, sometimes by a regulator, and the answer cannot be
     * "we blocked it but the record was in a buffer when the pod was rescheduled".
     * So actionable decisions are written before they are reported, and clean ones
     * are batched.
     */
    public boolean requiresSynchronousWrite() {
        return evaluation.decision().isActionable();
    }
}
