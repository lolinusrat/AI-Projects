package com.enterprise.ai.runtime.common.exception;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A policy other than budget, guardrail or approval refused the request.
 *
 * <p>The catch-all for the rules that have no dedicated exception: a profile not
 * permitted in this region, streaming attempted against a profile that forbids
 * it, an unknown model profile, a caller supplying system framing where the
 * prompt disallows it.
 */
public class PolicyViolationException extends RuntimeServiceException {

    public PolicyViolationException(String policy, String message) {
        super(ErrorType.POLICY_VIOLATION, message, details(policy, message));
    }

    /** The caller named a model profile the control plane has not published. */
    public static PolicyViolationException unknownModelProfile(String profile) {
        return new PolicyViolationException("model-profile",
                "model profile '" + profile + "' is not published to this environment");
    }

    /** Data-residency: the profile may not execute in the caller's region. */
    public static PolicyViolationException regionNotPermitted(String profile, String region) {
        return new PolicyViolationException("data-residency",
                "model profile '" + profile + "' may not execute in region '" + region + "'");
    }

    /** The caller asked to stream a profile whose routing policy forbids streaming. */
    public static PolicyViolationException streamingNotPermitted(String profile) {
        return new PolicyViolationException("routing",
                "model profile '" + profile + "' may not be executed on the streaming endpoint");
    }

    /** The caller supplied system framing for a prompt that does not allow it. */
    public static PolicyViolationException callerSystemPromptNotPermitted(String promptId) {
        return new PolicyViolationException("prompt",
                "prompt '" + promptId + "' does not permit caller-supplied system framing");
    }

    private static Map<String, Object> details(String policy, String message) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("policy", policy);
        details.put("reasons", java.util.List.of(message));
        return details;
    }
}
