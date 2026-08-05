package com.enterprise.ai.control.common.exception;

/**
 * Base of every failure this plane raises deliberately.
 *
 * <p>Each carries an {@link ErrorCode} so the API edge can map it to a status and
 * a machine-readable body without a chain of {@code instanceof} checks, and
 * without any domain class importing a web type to say what went wrong.
 */
public abstract class ControlPlaneException extends RuntimeException {

    private final ErrorCode code;

    protected ControlPlaneException(ErrorCode code, String message) {
        super(message);
        this.code = code;
    }

    protected ControlPlaneException(ErrorCode code, String message, Throwable cause) {
        super(message, cause);
        this.code = code;
    }

    public ErrorCode code() {
        return code;
    }
}
