package com.enterprise.ai.guardrail.common.error;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.decision.Phase;
import java.util.List;
import java.util.Map;

/**
 * Thrown when a caller asks for evaluation in a mode where a violation is an error.
 *
 * <h2>Not what the evaluation endpoints throw</h2>
 *
 * <p>Worth stating plainly, because the name invites the opposite assumption: a
 * blocked request is <strong>not</strong> an exception on the
 * {@code /internal/guardrails/*} endpoints. Those return HTTP 200 with a
 * {@code BLOCK} decision, because a block is this service working correctly — it
 * was asked what to do and it answered. Signalling it as a 4xx or 5xx would make
 * every dashboard treat successful enforcement as a service fault, and would make
 * "guardrail error rate" a metric that spikes precisely when the guardrail is
 * doing its job.
 *
 * <p>This exists for the embedded path: callers that use this service's
 * evaluation classes in-process and asked, explicitly, to have violations raised
 * rather than returned. The Runtime Service does not; it reads the decision.
 *
 * @see com.enterprise.ai.guardrail.common.decision.Decision
 */
public class GuardrailViolationException extends GuardrailException {

    private static final long serialVersionUID = 1L;

    private final transient List<GuardrailCheck> violatedChecks;
    private final Phase phase;

    public GuardrailViolationException(Phase phase, List<GuardrailCheck> violatedChecks, String message) {
        super(GuardrailErrorCode.INVALID_REQUEST, message, Map.of(
                "phase", String.valueOf(phase),
                "checks", violatedChecks == null ? "" : violatedChecks.stream()
                        .map(Enum::name).reduce((a, b) -> a + "," + b).orElse("")), null);
        this.phase = phase;
        this.violatedChecks = violatedChecks == null ? List.of() : List.copyOf(violatedChecks);
    }

    public List<GuardrailCheck> violatedChecks() {
        return violatedChecks;
    }

    public Phase phase() {
        return phase;
    }
}
