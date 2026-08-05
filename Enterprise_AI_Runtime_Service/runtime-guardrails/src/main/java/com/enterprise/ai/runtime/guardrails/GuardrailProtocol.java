package com.enterprise.ai.runtime.guardrails;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.util.List;
import java.util.Map;

/**
 * The wire contract between the Runtime Service and the Guardrail Service.
 *
 * <p>In one file, like the SDK's protocol, because it is an interface between
 * two independently deployed components and a reviewer should be able to read
 * the whole of it at once.
 *
 * <p>Note what the request carries: system framing and user text as
 * <em>separate</em> fields. A guardrail service handed one concatenated blob
 * cannot tell operator instruction from user input, and prompt-injection
 * detection is precisely the task of noticing when the second is trying to
 * impersonate the first.
 */
public final class GuardrailProtocol {

    private GuardrailProtocol() {
    }

    /**
     * A request to evaluate text.
     *
     * @param phase        {@code input} or {@code output}
     * @param checks       which checks to run, by name
     * @param systemText   operator-authored framing; trusted
     * @param userText     caller-supplied content; untrusted
     * @param outputText   generated text, on output evaluation
     * @param contextTexts retrieved documents, so groundedness can be assessed
     * @param attributes   request identity, for the guardrail service's own audit
     */
    public record EvaluationRequest(
            String phase,
            List<String> checks,
            String systemText,
            String userText,
            String outputText,
            List<String> contextTexts,
            Map<String, String> attributes) {
    }

    /**
     * The verdict.
     *
     * <p>A tolerant reader: the guardrail service is retrained and extended far
     * more often than this one is released, so it must be able to add fields and
     * report findings from detectors this version has never heard of.
     *
     * @param allowed  whether execution may proceed
     * @param findings what the checks reported
     * @param redacted the text with offending spans removed, when redaction was requested
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EvaluationResponse(
            boolean allowed,
            List<Finding> findings,
            String redacted) {
    }

    /**
     * One thing a detector found.
     *
     * @param check      the check that fired, matching a policy check name
     * @param severity   {@code LOW}, {@code MEDIUM}, {@code HIGH} or {@code CRITICAL}
     * @param message    what to tell the caller; must not echo the offending text
     * @param detector   the detector, for false-positive tuning
     * @param confidence 0.0–1.0
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Finding(
            String check,
            String severity,
            String message,
            String detector,
            double confidence) {
    }
}
