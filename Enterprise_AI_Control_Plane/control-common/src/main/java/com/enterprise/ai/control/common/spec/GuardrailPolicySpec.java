package com.enterprise.ai.control.common.spec;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.validation.ValidationResult;
import java.time.Duration;
import java.util.EnumSet;
import java.util.Set;

/**
 * Which safety checks run, and what a violation does.
 *
 * <p>The Control Plane owns this policy and executes none of it. Detectors live
 * in the guardrail service; the Runtime Service invokes them. What is governed
 * here is the decision — which checks apply to which use case, whether a
 * violation blocks or redacts, and what happens when the detector itself is
 * down.
 *
 * <p>That last one is the setting worth reviewing. {@code failOpen} decides
 * whether a guardrail outage becomes an availability incident or a control
 * failure, and it is deliberately a governed, approved, audited field rather
 * than something the runtime infers under load. A guardrail that stops applying
 * when its service is unhealthy is not a control: an outage becomes the cheapest
 * way to bypass it, and the audit trail shows a clean run of allowed requests.
 *
 * @param description  what this policy is for
 * @param inputChecks  applied to the composed prompt before inference
 * @param outputChecks applied to generated text before it reaches the caller
 * @param failureMode  what a violation does to the response
 * @param timeout      how long the guardrail service gets before it counts as unavailable
 * @param failOpen     whether traffic proceeds when the guardrail service is unavailable
 * @param severity     the risk tier this policy is written for; drives review requirements
 */
public record GuardrailPolicySpec(
        String description,
        Set<Check> inputChecks,
        Set<Check> outputChecks,
        FailureMode failureMode,
        Duration timeout,
        boolean failOpen,
        Severity severity) implements ConfigurationSpec {

    /** Checks that only make sense before inference. */
    private static final Set<Check> INPUT_ONLY = EnumSet.of(
            Check.PROMPT_INJECTION, Check.JAILBREAK);

    /** Checks that need a generated response to examine. */
    private static final Set<Check> OUTPUT_ONLY = EnumSet.of(
            Check.HALLUCINATION, Check.CITATION_VALIDATION, Check.SCHEMA_VALIDATION);

    public GuardrailPolicySpec {
        inputChecks = inputChecks == null ? Set.of() : Set.copyOf(inputChecks);
        outputChecks = outputChecks == null ? Set.of() : Set.copyOf(outputChecks);
        failureMode = failureMode == null ? FailureMode.BLOCK : failureMode;
        timeout = timeout == null ? Duration.ofSeconds(2) : timeout;
        severity = severity == null ? Severity.STANDARD : severity;
    }

    @Override
    public ConfigurationKind kind() {
        return ConfigurationKind.GUARDRAIL_POLICY;
    }

    @Override
    public void validate(ValidationResult result) {
        result.addIf(inputChecks.isEmpty() && outputChecks.isEmpty(), "spec.inputChecks",
                        "a guardrail policy with no checks governs nothing;"
                                + " leave the use case unbound instead of binding an empty policy")
                .addIf(timeout.isNegative() || timeout.isZero(), "spec.timeout",
                        "timeout must be positive")
                .addIf(timeout.toSeconds() > 10, "spec.timeout",
                        "a guardrail timeout above 10s is added to every request's latency")
                // A high-risk policy that fails open is a contradiction that reads
                // as an oversight in review, because the two fields are usually
                // decided by different people at different times.
                .addIf(failOpen && severity == Severity.CRITICAL, "spec.failOpen",
                        "a CRITICAL policy must not fail open; a detector outage would"
                                + " silently disable the control it exists to enforce")
                .addIf(failOpen && failureMode == FailureMode.BLOCK, "spec.failOpen",
                        "failureMode BLOCK with failOpen true is contradictory:"
                                + " violations are refused but an outage lets everything through");

        for (Check check : inputChecks) {
            result.addIf(OUTPUT_ONLY.contains(check), "spec.inputChecks",
                    check + " needs a generated response and cannot run before inference");
        }
        for (Check check : outputChecks) {
            result.addIf(INPUT_ONLY.contains(check), "spec.outputChecks",
                    check + " examines the prompt and has no meaning after inference");
        }
    }

    /**
     * The vocabulary a policy uses to request a detector.
     *
     * <p>Matches the Runtime Service's check enumeration exactly. Adding a
     * detector to the guardrail service does not require a change here; adding a
     * <em>kind</em> of detector does, and that is the point at which someone
     * should be deciding which policies get it.
     */
    public enum Check {

        /** Attempts to override the operator's instructions. */
        PROMPT_INJECTION,

        /** Attempts to elicit prohibited behaviour. */
        JAILBREAK,

        /** Personal data in the prompt or the response. */
        PII,

        /** Enterprise content rules. */
        CONTENT_POLICY,

        /** Claims unsupported by retrieved context. */
        HALLUCINATION,

        /** Citations that do not exist in the retrieved set. */
        CITATION_VALIDATION,

        /** Output that does not parse against the caller's schema. */
        SCHEMA_VALIDATION,

        /** Harmful or unsafe generated content. */
        CONTENT_SAFETY
    }

    /** What a violation does. */
    public enum FailureMode {

        /** Refuse the request. */
        BLOCK,

        /** Serve the response with offending spans removed. */
        REDACT,

        /** Serve it unchanged, recording the finding for review. */
        ANNOTATE
    }

    /** The risk tier a policy is written for. Governs how it may be configured and reviewed. */
    public enum Severity {

        /** Low-risk internal traffic. */
        STANDARD,

        /** Customer-facing or regulated traffic. */
        ELEVATED,

        /** Traffic where a control failure is a reportable event. */
        CRITICAL;

        /** Whether a change at this tier needs a security administrator, not just any reviewer. */
        public boolean requiresSecurityReview() {
            return this != STANDARD;
        }
    }
}
