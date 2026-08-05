package com.enterprise.ai.runtime.common.guardrail;

import com.enterprise.ai.runtime.common.policy.GuardrailPolicy;
import java.util.List;
import java.util.Objects;

/**
 * What the guardrail service concluded about one piece of text.
 *
 * <p>A decision, not an exception. The stage that requested it decides what a
 * violation means, because that depends on the policy's failure mode — the same
 * finding blocks a request under {@code BLOCK} and merely annotates it under
 * {@code ANNOTATE}. Throwing from the executor would hard-code one of those.
 *
 * @param allowed    whether execution may proceed
 * @param findings   everything the checks reported, including non-blocking findings
 * @param redacted   the text with offending spans removed, when the policy redacts
 * @param phase      which side of inference this decision covers
 * @param evaluated  whether the checks actually ran; false when the service was
 *                   unavailable and policy allowed traffic through anyway
 */
public record GuardrailDecision(
        boolean allowed,
        List<Finding> findings,
        String redacted,
        Phase phase,
        boolean evaluated) {

    public GuardrailDecision {
        findings = findings == null ? List.of() : List.copyOf(findings);
        Objects.requireNonNull(phase, "phase");
    }

    public static GuardrailDecision allow(Phase phase) {
        return new GuardrailDecision(true, List.of(), null, phase, true);
    }

    /** The decision recorded when the guardrail service was unavailable and policy failed open. */
    public static GuardrailDecision notEvaluated(Phase phase) {
        return new GuardrailDecision(true, List.of(), null, phase, false);
    }

    public static GuardrailDecision block(Phase phase, List<Finding> findings) {
        return new GuardrailDecision(false, findings, null, phase, true);
    }

    public static GuardrailDecision redact(Phase phase, List<Finding> findings, String redacted) {
        return new GuardrailDecision(true, findings, redacted, phase, true);
    }

    public boolean hasFindings() {
        return !findings.isEmpty();
    }

    /** The check names that fired, for the error body the caller receives. */
    public List<String> violatedChecks() {
        return findings.stream().map(finding -> finding.check().name()).distinct().sorted().toList();
    }

    /** Human-readable reasons, which the SDK surfaces on its guardrail exception. */
    public List<String> reasons() {
        return findings.stream().map(Finding::message).toList();
    }

    /**
     * One thing a check found.
     *
     * @param check      which check fired
     * @param severity   how serious it is
     * @param message    what to tell the caller; must not echo the offending text back
     * @param detector   the detector that produced it, for tuning false positives
     * @param confidence detector confidence, 0.0–1.0
     */
    public record Finding(
            GuardrailPolicy.Check check,
            Severity severity,
            String message,
            String detector,
            double confidence) {

        public Finding {
            Objects.requireNonNull(check, "check");
            severity = severity == null ? Severity.HIGH : severity;
            message = message == null ? check.name() : message;
        }
    }

    /** How serious a finding is. Only {@link #HIGH} and above block under {@code BLOCK} mode. */
    public enum Severity {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    /** Which side of inference a decision covers. */
    public enum Phase {
        INPUT, OUTPUT
    }
}
