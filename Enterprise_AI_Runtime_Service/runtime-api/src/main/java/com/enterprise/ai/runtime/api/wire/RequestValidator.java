package com.enterprise.ai.runtime.api.wire;

import com.enterprise.ai.runtime.common.exception.InvalidRequestException;
import java.util.ArrayList;
import java.util.List;

/**
 * Rejects requests that cannot be executed, before anything is resolved or spent.
 *
 * <p>Every message names the field and says what would be valid. These are read
 * by an application developer during integration, not by an operator during an
 * incident, and "invalid request" without a field name costs somebody an
 * afternoon.
 *
 * <p>All violations are collected rather than reported one at a time. Fixing a
 * request three round-trips in a row because each attempt reveals one more
 * problem is a bad first hour with a platform.
 */
public class RequestValidator {

    /** Ceiling on conversation history, to bound the work a single request can demand. */
    private static final int MAX_HISTORY_MESSAGES = 200;

    /** Ceiling on variable count, for the same reason. */
    private static final int MAX_VARIABLES = 100;

    /**
     * Validates a payload.
     *
     * @param payload the inbound request
     * @throws InvalidRequestException if it cannot be executed
     */
    public void validate(RuntimeProtocol.ChatPayload payload) {
        List<String> violations = new ArrayList<>();

        boolean hasPromptId = isPresent(payload.promptId());
        boolean hasPromptText = isPresent(payload.prompt());

        if (hasPromptId && hasPromptText) {
            // Two ways of saying where the instruction comes from. Guessing which
            // one was meant would mean sometimes running text the caller believed
            // was governed by the registry.
            violations.add("'promptId' and 'prompt' are mutually exclusive: supply one, not both");
        } else if (!hasPromptId && !hasPromptText) {
            violations.add("supply either 'promptId' (an approved prompt reference) "
                    + "or 'prompt' (literal text)");
        }

        if (isPresent(payload.promptVersion()) && !hasPromptId) {
            violations.add("'promptVersion' pins a version of 'promptId' and has no meaning "
                    + "with literal prompt text");
        }

        if (payload.temperature() != null
                && (payload.temperature() < 0.0d || payload.temperature() > 2.0d)) {
            violations.add("'temperature' must be between 0.0 and 2.0");
        }

        if (payload.maxOutputTokens() != null && payload.maxOutputTokens() <= 0) {
            violations.add("'maxOutputTokens' must be positive");
        }

        if (payload.rag() != null && payload.rag().topK() != null && payload.rag().topK() <= 0) {
            violations.add("'rag.topK' must be positive");
        }

        if (payload.messages() != null && payload.messages().size() > MAX_HISTORY_MESSAGES) {
            violations.add("'messages' may not exceed " + MAX_HISTORY_MESSAGES + " turns");
        }

        if (payload.variables() != null && payload.variables().size() > MAX_VARIABLES) {
            violations.add("'variables' may not exceed " + MAX_VARIABLES + " entries");
        }

        if (payload.responseSchema() != null && !payload.responseSchema().isObject()) {
            violations.add("'responseSchema' must be a JSON Schema object");
        }

        if (!violations.isEmpty()) {
            throw new InvalidRequestException(violations);
        }
    }

    private boolean isPresent(String value) {
        return value != null && !value.isBlank();
    }
}
