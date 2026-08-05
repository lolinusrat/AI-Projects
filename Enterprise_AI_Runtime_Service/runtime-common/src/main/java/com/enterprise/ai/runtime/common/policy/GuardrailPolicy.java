package com.enterprise.ai.runtime.common.policy;

import java.time.Duration;
import java.util.List;

/**
 * Which safety checks run, and what happens when one fires.
 *
 * @param inputChecks  checks applied to the composed prompt before inference
 * @param outputChecks checks applied to generated text before it reaches the caller
 * @param failureMode  what a violation does to the response
 * @param timeout      how long the guardrail service gets before it is considered unavailable
 * @param failOpen     what to do when the guardrail service itself is unavailable
 */
public record GuardrailPolicy(
        List<Check> inputChecks,
        List<Check> outputChecks,
        FailureMode failureMode,
        Duration timeout,
        boolean failOpen) {

    public static final GuardrailPolicy DISABLED =
            new GuardrailPolicy(List.of(), List.of(), FailureMode.BLOCK, Duration.ofSeconds(2), false);

    public GuardrailPolicy {
        inputChecks = inputChecks == null ? List.of() : List.copyOf(inputChecks);
        outputChecks = outputChecks == null ? List.of() : List.copyOf(outputChecks);
        failureMode = failureMode == null ? FailureMode.BLOCK : failureMode;
        timeout = timeout == null ? Duration.ofSeconds(2) : timeout;
    }

    public boolean hasInputChecks() {
        return !inputChecks.isEmpty();
    }

    public boolean hasOutputChecks() {
        return !outputChecks.isEmpty();
    }

    /**
     * A named check. The implementations live in the guardrail service; this
     * enumeration is only the vocabulary the policy uses to ask for them, so
     * adding a detector there does not require a model change here.
     */
    public enum Check {

        // Pre-inference.
        PROMPT_INJECTION,
        JAILBREAK,
        PII,
        CONTENT_POLICY,

        // Post-inference.
        HALLUCINATION,
        CITATION_VALIDATION,
        SCHEMA_VALIDATION,
        CONTENT_SAFETY
    }

    /** What a violation does. */
    public enum FailureMode {

        /** Refuse the request. The caller sees a typed guardrail violation. */
        BLOCK,

        /** Serve the response with offending spans removed. */
        REDACT,

        /** Serve the response unchanged, recording the finding for review. */
        ANNOTATE
    }

    /**
     * Whether a guardrail-service outage should let traffic through.
     *
     * <p>The default is fail-closed, and that default is the point. A guardrail
     * that stops being enforced the moment its service is unhealthy is not a
     * control — an outage becomes the cheapest way to bypass it, and the audit
     * trail will show a clean run of allowed requests. Fail-open is available
     * because some low-risk use cases genuinely prefer availability, but it is an
     * explicit per-policy decision made in the control plane, not a fallback this
     * service chooses on its own under load.
     */
    public boolean allowsTrafficWhenUnavailable() {
        return failOpen;
    }
}
