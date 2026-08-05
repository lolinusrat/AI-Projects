package com.enterprise.ai.guardrail.common.result;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Severity;
import com.enterprise.ai.guardrail.common.evidence.Evidence;
import java.time.Duration;
import java.util.List;
import java.util.Objects;

/**
 * What one guardrail concluded.
 *
 * <h2>The proposed decision is a recommendation, not the verdict</h2>
 *
 * <p>A detector reports {@link #decision()} as what it would do <em>if it were the
 * only check running</em>. It is not the answer the caller receives: the
 * aggregator weighs it against every other result and against the profile's
 * thresholds, and routinely overrides it in both directions. A detector proposing
 * {@code BLOCK} in an advisory-only profile ends up as a warning; three detectors
 * proposing {@code WARN} can add up to a block. Detectors that tried to decide the
 * final outcome themselves would each need the whole policy, and the first one to
 * be wrong about it would be unappealable.
 *
 * <h2>Status is not severity</h2>
 *
 * <p>{@link #status()} answers "did this check actually run?", which is a
 * different question from "what did it find?" and must never be collapsed into
 * it. A detector that threw an exception has found nothing — and a system that
 * treats *found nothing* as *clean* has just made every crash into an allow. The
 * aggregator reads this field explicitly and applies the policy's failure mode to
 * anything that did not reach {@link ExecutionStatus#COMPLETED}.
 *
 * @param guardrailId the detector, stable across releases; identifies it in metrics and evidence
 * @param check       the check it was answering
 * @param decision    what this detector would do on its own
 * @param severity    the most serious thing it found
 * @param confidence  0.0–1.0, aggregate confidence across its evidence
 * @param evidence    everything it found; may be empty on an allow
 * @param message     caller-safe explanation; must never echo the offending text
 * @param duration    wall-clock execution time, for the slow-detector budget
 * @param status      whether the detector actually completed
 */
public record GuardrailResult(
        String guardrailId,
        GuardrailCheck check,
        Decision decision,
        Severity severity,
        double confidence,
        List<Evidence> evidence,
        String message,
        Duration duration,
        ExecutionStatus status) {

    public GuardrailResult {
        Objects.requireNonNull(guardrailId, "guardrailId");
        Objects.requireNonNull(check, "check");
        decision = decision == null ? Decision.ALLOW : decision;
        severity = severity == null ? Severity.INFO : severity;
        evidence = evidence == null ? List.of() : List.copyOf(evidence);
        duration = duration == null ? Duration.ZERO : duration;
        status = status == null ? ExecutionStatus.COMPLETED : status;
        confidence = Double.isNaN(confidence) ? 0.0d : Math.max(0.0d, Math.min(1.0d, confidence));
    }

    /** A clean result: the detector ran and found nothing. */
    public static GuardrailResult clean(String guardrailId, GuardrailCheck check, Duration duration) {
        return new GuardrailResult(guardrailId, check, Decision.ALLOW, Severity.INFO, 0.0d,
                List.of(), null, duration, ExecutionStatus.COMPLETED);
    }

    /**
     * A result for a detector the policy did not ask for.
     *
     * <p>Distinct from {@link #clean} on purpose. "We did not look" and "we looked
     * and it was fine" produce identical decisions today and completely different
     * answers to an auditor asking why a leaked key was served in March.
     */
    public static GuardrailResult skipped(String guardrailId, GuardrailCheck check, String why) {
        return new GuardrailResult(guardrailId, check, Decision.ALLOW, Severity.INFO, 0.0d,
                List.of(), why, Duration.ZERO, ExecutionStatus.SKIPPED);
    }

    /** A detector that failed. The aggregator, not this record, decides what that costs. */
    public static GuardrailResult failed(String guardrailId, GuardrailCheck check,
                                         Duration duration, String message) {
        return new GuardrailResult(guardrailId, check, Decision.ALLOW, Severity.INFO, 0.0d,
                List.of(), message, duration, ExecutionStatus.ERROR);
    }

    /** A detector that exceeded its share of the policy's time budget. */
    public static GuardrailResult timedOut(String guardrailId, GuardrailCheck check, Duration budget) {
        return new GuardrailResult(guardrailId, check, Decision.ALLOW, Severity.INFO, 0.0d,
                List.of(), "detector exceeded its budget of " + budget.toMillis() + "ms",
                budget, ExecutionStatus.TIMED_OUT);
    }

    /** Starts a builder for a detector that found something. */
    public static Builder builder(String guardrailId, GuardrailCheck check) {
        return new Builder(guardrailId, check);
    }

    public boolean hasEvidence() {
        return !evidence.isEmpty();
    }

    /** Whether the detector produced a usable answer. */
    public boolean completed() {
        return status == ExecutionStatus.COMPLETED;
    }

    /** Whether the detector was asked to run and did not produce an answer. */
    public boolean failedToComplete() {
        return status == ExecutionStatus.ERROR || status == ExecutionStatus.TIMED_OUT;
    }

    /** Whether this detector's evidence can drive a redaction. */
    public boolean isRedactable() {
        return evidence.stream().anyMatch(Evidence::isRedactable);
    }

    /** Whether a detector completed, ran, and reached anything at or above {@code threshold}. */
    public boolean reaches(Severity threshold) {
        return completed() && severity.atLeast(threshold) && hasEvidence();
    }

    /** Whether the detector actually ran. */
    public enum ExecutionStatus {

        /** Ran to completion. Its finding, or lack of one, can be trusted. */
        COMPLETED,

        /** The policy did not request this check. */
        SKIPPED,

        /** Threw. Its silence means nothing. */
        ERROR,

        /** Exceeded its time budget. Its silence means nothing. */
        TIMED_OUT
    }

    /** Assembles a result, deriving severity and confidence from the evidence added. */
    public static final class Builder {

        private final String guardrailId;
        private final GuardrailCheck check;
        private final java.util.List<Evidence> evidence = new java.util.ArrayList<>();
        private Decision decision;
        private Severity severity;
        private Double confidence;
        private String message;
        private Duration duration = Duration.ZERO;

        private Builder(String guardrailId, GuardrailCheck check) {
            this.guardrailId = Objects.requireNonNull(guardrailId, "guardrailId");
            this.check = Objects.requireNonNull(check, "check");
        }

        public Builder evidence(Evidence value) {
            if (value != null) {
                evidence.add(value);
            }
            return this;
        }

        public Builder evidence(List<Evidence> values) {
            if (values != null) {
                values.stream().filter(Objects::nonNull).forEach(evidence::add);
            }
            return this;
        }

        public Builder decision(Decision value) {
            this.decision = value;
            return this;
        }

        public Builder severity(Severity value) {
            this.severity = value;
            return this;
        }

        public Builder confidence(double value) {
            this.confidence = value;
            return this;
        }

        public Builder message(String value) {
            this.message = value;
            return this;
        }

        public Builder duration(Duration value) {
            this.duration = value;
            return this;
        }

        /**
         * Builds, filling in severity and confidence from the evidence when the
         * detector did not state them.
         *
         * <p>Severity defaults to the most serious piece of evidence and
         * confidence to the <em>highest</em>, not the mean. Averaging is the
         * tempting choice and the wrong one: a detector that is 99% sure it found
         * an AWS key and 10% sure about a phone number has not made a 55%-confident
         * finding. The strongest signal is the one the decision rests on.
         */
        public GuardrailResult build() {
            Severity resolvedSeverity = severity;
            double resolvedConfidence = confidence == null ? 0.0d : confidence;

            if (resolvedSeverity == null) {
                resolvedSeverity = evidence.stream()
                        .map(Evidence::severity)
                        .reduce(Severity.INFO, Severity::max);
            }
            if (confidence == null) {
                resolvedConfidence = evidence.stream()
                        .mapToDouble(Evidence::confidence)
                        .max()
                        .orElse(0.0d);
            }
            Decision resolvedDecision = decision == null
                    ? (evidence.isEmpty() ? Decision.ALLOW : Decision.WARN)
                    : decision;

            return new GuardrailResult(guardrailId, check, resolvedDecision, resolvedSeverity,
                    resolvedConfidence, evidence, message, duration, ExecutionStatus.COMPLETED);
        }
    }
}
