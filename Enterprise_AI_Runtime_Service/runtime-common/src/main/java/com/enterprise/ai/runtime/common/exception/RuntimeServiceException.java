package com.enterprise.ai.runtime.common.exception;

import java.util.Map;

/**
 * Base of every failure this service reports to a caller.
 *
 * <p>Each subclass carries an {@code errorType} — the discriminator the SDK
 * switches on to produce a typed client-side exception — and a {@code details}
 * map holding the fields that type needs. Keeping both on the exception means
 * the edge never has to reconstruct, from a Java type, what the wire body should
 * say; it serialises what the exception already knows. That is the difference
 * between a contract and a convention, and it is why adding a failure mode here
 * cannot silently produce an error body the SDK will not recognise.
 *
 * <p>Deliberately <em>not</em> carrying an HTTP status. Status is a transport
 * concern, mapped once at the edge. A domain module that imported
 * {@code HttpStatus} to raise an exception would have acquired a dependency on
 * being served over HTTP, which is exactly the coupling that makes a service
 * impossible to drive from a queue later.
 *
 * @see com.enterprise.ai.runtime.common.exception.ErrorType
 */
public abstract class RuntimeServiceException extends RuntimeException {

    private final String errorType;
    private final transient Map<String, Object> details;

    protected RuntimeServiceException(String errorType, String message, Map<String, Object> details) {
        this(errorType, message, details, null);
    }

    protected RuntimeServiceException(String errorType, String message, Map<String, Object> details,
                                      Throwable cause) {
        super(message, cause);
        this.errorType = errorType;
        this.details = details == null ? Map.of() : Map.copyOf(details);
    }

    /** The wire discriminator, e.g. {@code budget_exceeded}. */
    public String errorType() {
        return errorType;
    }

    /** Fields the SDK reads off this error type. Values must be JSON-renderable. */
    public Map<String, Object> details() {
        return details;
    }

    /**
     * Whether another attempt could plausibly succeed.
     *
     * <p>Defaults to false, and the default is the important half. Nearly
     * everything in this hierarchy is a policy decision — a refused budget, a
     * guardrail block, a missing prompt — and those fail identically on every
     * attempt. Retrying them multiplies load during exactly the incident that
     * produced them. Only failures that are genuinely transient override this.
     */
    public boolean retryable() {
        return false;
    }
}
