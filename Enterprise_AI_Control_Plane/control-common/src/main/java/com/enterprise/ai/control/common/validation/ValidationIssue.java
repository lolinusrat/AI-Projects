package com.enterprise.ai.control.common.validation;

/**
 * One thing wrong with a submitted or assembled configuration.
 *
 * @param path    where the problem is, e.g. {@code spec.limits[0].maxCost} or
 *                {@code use-case:retail-summary}
 * @param message what is wrong, phrased so the author can act on it without
 *                opening the source
 */
public record ValidationIssue(String path, String message) {

    public ValidationIssue {
        path = path == null || path.isBlank() ? "spec" : path;
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("a validation issue needs a message");
        }
    }

    @Override
    public String toString() {
        return path + ": " + message;
    }
}
