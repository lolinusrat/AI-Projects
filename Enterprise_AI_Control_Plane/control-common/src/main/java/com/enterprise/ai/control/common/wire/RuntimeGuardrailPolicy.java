package com.enterprise.ai.control.common.wire;

import java.time.Duration;
import java.util.List;

/**
 * Guardrails, as the Runtime Service receives it.
 *
 * <p>Mirrors {@code com.enterprise.ai.runtime.common.policy.GuardrailPolicy}.
 *
 * <p>The nested enums are declared here rather than reused from
 * {@link com.enterprise.ai.control.common.spec.GuardrailPolicySpec}, and the
 * projection between them is an exhaustive {@code switch}. That is the whole
 * reason for the duplication: adding a check to the specification without
 * deciding what the runtime should be told is a compile error, and renaming a
 * specification constant cannot silently change a wire value that six months of
 * published snapshots already contain.
 *
 * @param inputChecks  applied to the composed prompt before inference
 * @param outputChecks applied to generated text before it reaches the caller
 * @param failureMode  what a violation does
 * @param timeout      how long the guardrail service gets
 * @param failOpen     whether traffic proceeds when the guardrail service is unavailable
 */
public record RuntimeGuardrailPolicy(
        List<Check> inputChecks,
        List<Check> outputChecks,
        FailureMode failureMode,
        Duration timeout,
        boolean failOpen) {

    public RuntimeGuardrailPolicy {
        inputChecks = inputChecks == null ? List.of() : List.copyOf(inputChecks);
        outputChecks = outputChecks == null ? List.of() : List.copyOf(outputChecks);
    }

    /** The runtime's guardrail check vocabulary. Constant names are wire values. */
    public enum Check {
        PROMPT_INJECTION,
        JAILBREAK,
        PII,
        CONTENT_POLICY,
        HALLUCINATION,
        CITATION_VALIDATION,
        SCHEMA_VALIDATION,
        CONTENT_SAFETY
    }

    /** What a violation does. Constant names are wire values. */
    public enum FailureMode {
        BLOCK,
        REDACT,
        ANNOTATE
    }
}
