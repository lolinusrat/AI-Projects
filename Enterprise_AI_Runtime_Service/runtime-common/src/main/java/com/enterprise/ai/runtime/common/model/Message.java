package com.enterprise.ai.runtime.common.model;

import java.util.Objects;

/**
 * One conversation turn.
 *
 * <p>The distinction between {@link Role#SYSTEM} content and {@link Role#USER}
 * content is load-bearing rather than cosmetic: operator-authored instructions
 * and user-supplied text are treated differently by the guardrail stage, and
 * collapsing them into one string is what makes prompt injection undetectable.
 *
 * @param role    who produced this turn
 * @param content the text
 */
public record Message(Role role, String content) {

    public Message {
        Objects.requireNonNull(role, "role");
        Objects.requireNonNull(content, "content");
    }

    public static Message system(String content) {
        return new Message(Role.SYSTEM, content);
    }

    public static Message user(String content) {
        return new Message(Role.USER, content);
    }

    public static Message assistant(String content) {
        return new Message(Role.ASSISTANT, content);
    }
}
