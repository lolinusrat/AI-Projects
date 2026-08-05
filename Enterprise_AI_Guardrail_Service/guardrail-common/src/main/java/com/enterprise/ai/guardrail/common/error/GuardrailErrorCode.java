package com.enterprise.ai.guardrail.common.error;

/**
 * The error taxonomy, and the HTTP status each maps to.
 *
 * <p>The status mapping lives here rather than in the controller because the
 * distinction that matters — is this the caller's fault, ours, or the Control
 * Plane's? — is a property of the error, and scattering it across exception
 * handlers is how the same condition comes back as a 400 on one endpoint and a
 * 500 on another.
 */
public enum GuardrailErrorCode {

    /** The request did not name a profile, or named one that does not parse. */
    INVALID_REQUEST(400),

    /** The named guardrail profile is not in the published configuration. */
    POLICY_NOT_FOUND(404),

    /**
     * The published policy could not be resolved: the Control Plane is
     * unreachable and nothing usable is cached.
     */
    POLICY_RESOLUTION_FAILED(503),

    /** A detector threw. */
    RULE_EXECUTION_FAILED(500),

    /** Evaluation exceeded the profile's time budget. */
    EXECUTION_TIMEOUT(504),

    /**
     * Evidence could not be persisted.
     *
     * <p>A 500, and that is the point: audit is not optional, and a decision this
     * service cannot record is a decision it must not report as made. Degrading to
     * "allowed, but we lost the paperwork" is the failure mode that makes an audit
     * trail worthless.
     */
    EVIDENCE_PERSISTENCE_FAILED(500),

    /** The caller is not the Runtime Service. */
    UNAUTHORIZED(401),

    /** Authenticated, but not permitted to evaluate for this tenant. */
    FORBIDDEN(403),

    /** Anything unclassified. */
    INTERNAL_ERROR(500);

    private final int httpStatus;

    GuardrailErrorCode(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    public int httpStatus() {
        return httpStatus;
    }

    /** Whether the caller could plausibly fix this by retrying. */
    public boolean isRetryable() {
        return this == POLICY_RESOLUTION_FAILED || this == EXECUTION_TIMEOUT;
    }

    /** Whether this indicates a fault in the caller's request rather than in this service. */
    public boolean isClientError() {
        return httpStatus >= 400 && httpStatus < 500;
    }
}
