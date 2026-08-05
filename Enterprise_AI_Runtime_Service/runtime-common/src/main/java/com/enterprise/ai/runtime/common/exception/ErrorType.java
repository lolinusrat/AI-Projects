package com.enterprise.ai.runtime.common.exception;

/**
 * The wire discriminators this service emits in {@code error.type}.
 *
 * <p>Collected in one place because they are a published interface: the SDK
 * switches on these strings, and applications catch the exceptions that switch
 * produces. Changing one is a breaking protocol change, and it should be
 * impossible to make by accident while editing an exception class.
 */
public final class ErrorType {

    /** The request could not be understood or violated its own schema. */
    public static final String INVALID_REQUEST = "invalid_request";

    /** The referenced prompt has no approved version this caller may run. */
    public static final String PROMPT_NOT_FOUND = "prompt_not_found";

    /** A policy other than budget, guardrail or approval refused the request. */
    public static final String POLICY_VIOLATION = "policy_violation";

    /** A guardrail check blocked the request or the response. */
    public static final String GUARDRAIL_VIOLATION = "guardrail_violation";

    /** A spend or token ceiling was reached. */
    public static final String BUDGET_EXCEEDED = "budget_exceeded";

    /** A rate limit was reached. */
    public static final String RATE_LIMITED = "rate_limited";

    /** A human must approve before this request can execute. */
    public static final String APPROVAL_REQUIRED = "approval_required";

    /** A human declined this request. */
    public static final String APPROVAL_REJECTED = "approval_rejected";

    /** Retrieval failed. */
    public static final String RETRIEVAL_ERROR = "retrieval_error";

    /**
     * Inference failed upstream.
     *
     * <p>Named for the provider rather than for this service on purpose: the SDK
     * maps it to {@code ProviderException} so an application can tell "the model
     * failed" from "the platform failed" without parsing a message.
     */
    public static final String PROVIDER_ERROR = "provider_error";

    /** Evaluation failed, or refused the response. */
    public static final String EVALUATION_ERROR = "evaluation_error";

    /** The runtime has no usable configuration for this request. */
    public static final String CONFIGURATION_ERROR = "configuration_error";

    private ErrorType() {
    }
}
