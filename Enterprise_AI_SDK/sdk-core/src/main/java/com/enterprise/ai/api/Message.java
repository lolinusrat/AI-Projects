package com.enterprise.ai.api;

import java.util.Objects;

/**
 * A single turn in a conversation.
 *
 * @param role    who produced the content
 * @param content the text of the turn
 */
public record Message(Role role, String content) {

    public Message {
        Objects.requireNonNull(role, "role must not be null");
        Objects.requireNonNull(content, "content must not be null");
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

    /** Returns a copy of this message with different content, preserving the role. */
    public Message withContent(String newContent) {
        return new Message(role, newContent);
    }
}
