package com.enterprise.gateway.common.model;

/**
 * Role of a participant in a conversation, in the gateway's neutral vocabulary.
 *
 * <p>Adapters map these onto whatever the upstream API expects. OpenAI uses
 * lowercase strings and keeps the system prompt in the message list; Anthropic
 * hoists it to a top-level {@code system} field and has no system role at all;
 * Gemini calls the assistant {@code model} and wraps tool results in a
 * {@code function} role. The Runtime Service sees none of that.
 */
public enum Role {

    /** Operator instructions that frame the whole conversation. */
    SYSTEM,

    /** Input from the end user or the calling application. */
    USER,

    /** Output previously produced by the model, including its tool calls. */
    ASSISTANT,

    /** The result of executing a tool the model asked for. */
    TOOL
}
