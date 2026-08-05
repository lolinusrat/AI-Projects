package com.enterprise.gateway.common.error;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.lang.Nullable;

/**
 * Base of every failure the gateway raises.
 *
 * <p>Unchecked on purpose. These travel through reactive operators, where a
 * checked exception cannot cross a lambda boundary without being wrapped — and
 * a wrapped exception is one whose type nobody downstream can match on.
 *
 * <p>The {@code retryable} flag is the field that matters most to callers, and
 * it is the gateway's verdict rather than a restatement of the HTTP status. The
 * gateway is the only component that knows whether a 500 from a vendor was a
 * transient capacity blip or a permanently malformed request, so it decides
 * once, here, rather than leaving every caller to guess from a status code.
 */
public abstract class GatewayException extends RuntimeException {

    private final GatewayErrorCode errorCode;
    private final boolean retryable;
    private final transient Map<String, Object> details;

    protected GatewayException(GatewayErrorCode errorCode, String message) {
        this(errorCode, message, errorCode.retryableByDefault(), null);
    }

    protected GatewayException(GatewayErrorCode errorCode, String message, boolean retryable) {
        this(errorCode, message, retryable, null);
    }

    protected GatewayException(GatewayErrorCode errorCode, String message,
                               boolean retryable, @Nullable Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
        this.retryable = retryable;
        this.details = new LinkedHashMap<>();
    }

    public GatewayErrorCode errorCode() {
        return errorCode;
    }

    /** Whether the same request, sent to a different deployment, could plausibly succeed. */
    public boolean retryable() {
        return retryable;
    }

    /** How long the caller should wait before retrying, when the failure implies a wait. */
    @Nullable
    public Duration retryAfter() {
        return null;
    }

    /**
     * Structured detail serialised under {@code error.details}.
     *
     * <p>Must contain nothing that came out of a model and nothing from a
     * prompt: this is logged and returned across a service boundary, and it is
     * not the place for user content.
     */
    public Map<String, Object> details() {
        return Map.copyOf(details);
    }

    /** Adds a detail field. Returns {@code this} so it can be chained at the throw site. */
    protected GatewayException detail(String key, @Nullable Object value) {
        if (value != null) {
            details.put(key, value);
        }
        return this;
    }
}
