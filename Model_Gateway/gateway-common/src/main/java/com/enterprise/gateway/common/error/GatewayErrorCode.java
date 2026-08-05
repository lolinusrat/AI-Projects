package com.enterprise.gateway.common.error;

/**
 * The complete set of failures the gateway reports, each with its wire
 * discriminator, HTTP status and default retry verdict.
 *
 * <p>Every provider error is mapped onto one of these before it leaves the
 * gateway. A caller must never have to parse a vendor's error body to decide
 * what to do — that would put vendor knowledge back in the Runtime Service,
 * which is precisely what this component exists to prevent.
 *
 * <p>Two status choices are worth explaining, because the obvious answers are
 * wrong:
 *
 * <ul>
 *   <li>{@link #AUTHENTICATION_FAILED} is <strong>502, not 401</strong>. The
 *       caller's credential was fine; the <em>gateway's</em> vendor credential
 *       was rejected. Returning 401 would tell the Runtime Service its own
 *       token had expired, and it would helpfully re-authenticate and retry
 *       into the same wall. 502 says what actually happened: an upstream
 *       dependency of ours failed.
 *   <li>{@link #PROVIDER_RATE_LIMITED} is 429 and retryable, but
 *       {@link #QUOTA_EXCEEDED} is 429 and retryable only after the window
 *       rolls. Both surface {@code retryAfter} so the caller waits rather than
 *       hammering.
 * </ul>
 */
public enum GatewayErrorCode {

    /** The request was malformed or self-contradictory. Retrying it unchanged cannot help. */
    INVALID_REQUEST("invalid_request", 400, false),

    /** The model profile does not resolve to any deployment this gateway can reach. */
    MODEL_NOT_FOUND("model_not_found", 404, false),

    /** The request needs a capability the resolved model does not have. */
    CAPABILITY_NOT_SUPPORTED("capability_not_supported", 422, false),

    /** The prompt does not fit the model's context window, with room for the requested output. */
    CONTEXT_WINDOW_EXCEEDED("context_window_exceeded", 422, false),

    /** The gateway's own credential for the provider was rejected. An operator must act. */
    AUTHENTICATION_FAILED("authentication_failed", 502, false),

    /** A provider rate limit was hit, either the vendor's or the gateway's own budget for it. */
    PROVIDER_RATE_LIMITED("rate_limited", 429, true),

    /** The calling application exhausted its gateway quota. */
    QUOTA_EXCEEDED("quota_exceeded", 429, true),

    /** No provider capable of serving the request was available. */
    PROVIDER_UNAVAILABLE("provider_unavailable", 503, true),

    /** The provider did not respond within the deployment's timeout. */
    PROVIDER_TIMEOUT("provider_timeout", 504, true),

    /** The provider returned an error the gateway could not resolve into anything more specific. */
    PROVIDER_ERROR("provider_error", 502, false),

    /** The provider's payload did not match its documented shape, in either direction. */
    PROVIDER_MAPPING_ERROR("provider_mapping_error", 502, false);

    private final String wireType;
    private final int httpStatus;
    private final boolean retryableByDefault;

    GatewayErrorCode(String wireType, int httpStatus, boolean retryableByDefault) {
        this.wireType = wireType;
        this.httpStatus = httpStatus;
        this.retryableByDefault = retryableByDefault;
    }

    /**
     * The {@code error.type} discriminator on the wire.
     *
     * <p>These strings are a published contract. The Runtime Service and the SDK
     * switch on them, so renaming one is a breaking change to two components
     * that deploy on their own schedules.
     */
    public String wireType() {
        return wireType;
    }

    public int httpStatus() {
        return httpStatus;
    }

    /** Whether retrying the same request against a <em>different</em> deployment could succeed. */
    public boolean retryableByDefault() {
        return retryableByDefault;
    }

    /** Resolves a wire discriminator back to a code, for clients parsing a gateway error body. */
    public static GatewayErrorCode fromWireType(String wireType) {
        for (GatewayErrorCode code : values()) {
            if (code.wireType.equals(wireType)) {
                return code;
            }
        }
        return PROVIDER_ERROR;
    }
}
