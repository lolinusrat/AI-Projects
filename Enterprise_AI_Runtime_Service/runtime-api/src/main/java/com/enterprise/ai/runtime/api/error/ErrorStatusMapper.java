package com.enterprise.ai.runtime.api.error;

import com.enterprise.ai.runtime.api.wire.RuntimeProtocol;
import com.enterprise.ai.runtime.common.exception.ErrorType;
import com.enterprise.ai.runtime.common.exception.RuntimeServiceException;
import java.util.Map;
import org.springframework.http.HttpStatus;

/**
 * Maps the runtime's error vocabulary onto HTTP.
 *
 * <p>The one place status codes appear. Domain exceptions carry an
 * {@code errorType} and never a status, so nothing below the edge acquires a
 * dependency on being served over HTTP — the same failures would map just as
 * cleanly onto a queue protocol.
 *
 * <p>The SDK keys on {@code error.type} rather than on status, so these codes are
 * for everything <em>else</em>: proxies, load balancers, dashboards and the
 * humans reading an access log. Choosing them carelessly is how a policy refusal
 * ends up counted as a service error on an availability dashboard.
 */
public class ErrorStatusMapper {

    /**
     * The status for an error type.
     *
     * <p>Notable choices:
     *
     * <ul>
     *   <li>{@code 402 Payment Required} for a budget refusal. Rarely used, and
     *       exactly right: the request is well-formed and permitted, but the money
     *       has run out.</li>
     *   <li>{@code 422 Unprocessable Content} for a guardrail block. The request
     *       was understood and syntactically fine; its content is what was
     *       refused.</li>
     *   <li>{@code 428 Precondition Required} for a pending approval. It says
     *       "there is a step outstanding", which a retry with the same approval id
     *       can satisfy — unlike the {@code 403} used for a rejection, which is
     *       final.</li>
     *   <li><strong>4xx for policy refusals generally.</strong> They are not server
     *       errors. Returning 5xx would put every guardrail block and budget cap on
     *       the error-rate dashboard and page somebody for the platform working
     *       exactly as configured.</li>
     * </ul>
     */
    public HttpStatus statusFor(String errorType) {
        return switch (errorType) {
            case ErrorType.INVALID_REQUEST -> HttpStatus.BAD_REQUEST;
            case ErrorType.PROMPT_NOT_FOUND -> HttpStatus.NOT_FOUND;
            case ErrorType.POLICY_VIOLATION, ErrorType.APPROVAL_REJECTED -> HttpStatus.FORBIDDEN;
            case ErrorType.GUARDRAIL_VIOLATION -> HttpStatus.UNPROCESSABLE_ENTITY;
            case ErrorType.BUDGET_EXCEEDED -> HttpStatus.PAYMENT_REQUIRED;
            case ErrorType.RATE_LIMITED -> HttpStatus.TOO_MANY_REQUESTS;
            case ErrorType.APPROVAL_REQUIRED -> HttpStatus.PRECONDITION_REQUIRED;
            case ErrorType.CONFIGURATION_ERROR -> HttpStatus.SERVICE_UNAVAILABLE;
            case ErrorType.PROVIDER_ERROR, ErrorType.RETRIEVAL_ERROR, ErrorType.EVALUATION_ERROR ->
                    HttpStatus.BAD_GATEWAY;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
    }

    /** Builds the error body for a typed failure. */
    public RuntimeProtocol.ErrorBody toBody(RuntimeServiceException failure) {
        return new RuntimeProtocol.ErrorBody(failure.errorType(), failure.getMessage(),
                failure.details().isEmpty() ? null : failure.details());
    }

    /**
     * Builds the error body for an untyped failure.
     *
     * <p>The message is fixed rather than taken from the exception. An unexpected
     * exception's message can contain a connection string, a file path or a
     * fragment of a prompt, and an error body is the least controlled place any of
     * those could surface. The detail goes to the log, with the request id, which
     * is what the body offers instead.
     */
    public RuntimeProtocol.ErrorBody toUnexpectedBody(String requestId) {
        return new RuntimeProtocol.ErrorBody("internal_error",
                "the runtime service could not complete this request",
                Map.of("requestId", requestId));
    }
}
