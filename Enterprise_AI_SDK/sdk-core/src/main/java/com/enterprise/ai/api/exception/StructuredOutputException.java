package com.enterprise.ai.api.exception;

/**
 * The model's output could not be bound to the requested response type.
 *
 * <p>The raw text is retained so callers can log exactly what came back rather
 * than guessing at why the binding failed.
 */
public class StructuredOutputException extends EnterpriseAIException {

    private final String rawContent;
    private final Class<?> targetType;

    public StructuredOutputException(Class<?> targetType, String rawContent, String message, Throwable cause) {
        super("could not bind model output to " + targetType.getSimpleName() + ": " + message, cause);
        this.targetType = targetType;
        this.rawContent = rawContent;
    }

    public String rawContent() {
        return rawContent;
    }

    public Class<?> targetType() {
        return targetType;
    }
}
