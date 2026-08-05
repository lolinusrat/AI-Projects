package com.enterprise.ai.guardrail.common.error;

import java.util.Map;

/**
 * A detector threw.
 *
 * <p>Caught by the rule executor and converted into a failed
 * {@link com.enterprise.ai.guardrail.common.result.GuardrailResult} rather than
 * propagated, so that one broken detector does not take down evaluation of the
 * eleven that work. What the failure costs is then the profile's decision, not
 * the executor's: fail-closed profiles block, fail-open profiles warn.
 *
 * <p>It is still a real exception rather than a logged warning, because the
 * distinction between "this detector found nothing" and "this detector did not
 * run" has to survive all the way to the audit row.
 */
public class RuleExecutionException extends GuardrailException {

    private static final long serialVersionUID = 1L;

    private final String guardrailId;

    public RuleExecutionException(String guardrailId, Throwable cause) {
        super(GuardrailErrorCode.RULE_EXECUTION_FAILED,
                "guardrail '" + guardrailId + "' failed: " + describe(cause),
                Map.of("guardrailId", String.valueOf(guardrailId)), cause);
        this.guardrailId = guardrailId;
    }

    public String guardrailId() {
        return guardrailId;
    }

    /**
     * Describes the cause by type and message.
     *
     * <p>Deliberately not the stack trace or a {@code toString()} of anything the
     * detector was holding: this message reaches an error body, and a detector
     * that fails while matching against user input tends to have that input in
     * scope. A {@code StringIndexOutOfBoundsException} whose message quotes the
     * offending span would exfiltrate exactly what the detector existed to catch.
     */
    private static String describe(Throwable cause) {
        if (cause == null) {
            return "unknown cause";
        }
        return cause.getClass().getSimpleName();
    }
}
