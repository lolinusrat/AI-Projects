package com.enterprise.ai.runtime.common.exception;

import com.enterprise.ai.runtime.common.guardrail.GuardrailDecision;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A guardrail check refused the prompt or the response.
 *
 * <p>The message and details name the check that fired and why, but never echo
 * the offending text. Returning the input that tripped a prompt-injection
 * detector hands an attacker a free oracle for tuning the next attempt, and
 * returning the output that tripped a PII detector re-emits the PII through the
 * error path that was supposed to contain it.
 */
public class GuardrailViolationException extends RuntimeServiceException {

    private final GuardrailDecision.Phase phase;

    public GuardrailViolationException(GuardrailDecision decision) {
        super(ErrorType.GUARDRAIL_VIOLATION,
                "guardrail check failed on " + decision.phase().name().toLowerCase(java.util.Locale.ROOT)
                        + ": " + String.join(", ", decision.violatedChecks()),
                details(decision));
        this.phase = decision.phase();
    }

    public GuardrailDecision.Phase phase() {
        return phase;
    }

    private static Map<String, Object> details(GuardrailDecision decision) {
        Map<String, Object> details = new LinkedHashMap<>();
        List<String> checks = decision.violatedChecks();
        // The SDK reads a single `guardrail` plus a `reasons` array; give it the
        // first check as the headline and every reason underneath.
        details.put("guardrail", checks.isEmpty() ? "unknown" : checks.get(0));
        details.put("checks", checks);
        details.put("reasons", decision.reasons());
        details.put("phase", decision.phase().name().toLowerCase(java.util.Locale.ROOT));
        return details;
    }
}
