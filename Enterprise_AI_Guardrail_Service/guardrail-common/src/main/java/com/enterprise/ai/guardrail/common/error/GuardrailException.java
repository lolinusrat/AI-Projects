package com.enterprise.ai.guardrail.common.error;

import java.util.Map;
import java.util.Objects;

/**
 * The root of this service's error taxonomy.
 *
 * <p>Unchecked. A detector cannot meaningfully recover from a policy that will
 * not resolve, and threading checked exceptions through a reactive pipeline
 * produces wrapper types rather than better handling.
 *
 * <p>{@link #details()} carries structured context — the profile that was not
 * found, the detector that failed — for the error body and the audit row.
 * Formatting that into the message instead means the API layer has to parse
 * English to build a machine-readable response.
 */
public abstract class GuardrailException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final GuardrailErrorCode errorCode;
    private final transient Map<String, String> details;

    protected GuardrailException(GuardrailErrorCode errorCode, String message) {
        this(errorCode, message, Map.of(), null);
    }

    protected GuardrailException(GuardrailErrorCode errorCode, String message, Throwable cause) {
        this(errorCode, message, Map.of(), cause);
    }

    protected GuardrailException(GuardrailErrorCode errorCode, String message,
                                 Map<String, String> details, Throwable cause) {
        super(message, cause);
        this.errorCode = Objects.requireNonNull(errorCode, "errorCode");
        this.details = details == null ? Map.of() : Map.copyOf(details);
    }

    public GuardrailErrorCode errorCode() {
        return errorCode;
    }

    public Map<String, String> details() {
        return details;
    }

    public int httpStatus() {
        return errorCode.httpStatus();
    }
}
