package com.enterprise.ai.api;

/**
 * Role of a participant in a chat conversation.
 *
 * <p>Provider adapters are responsible for mapping these onto whatever the
 * upstream API expects (OpenAI uses lowercase strings, Anthropic keeps the
 * system prompt out of the message list entirely, Gemini calls the assistant
 * "model", and so on). Application code never sees those differences.
 */
public enum Role {

    /** Operator instructions that frame the whole conversation. */
    SYSTEM,

    /** Input from the end user or the calling application. */
    USER,

    /** Output previously produced by the model. */
    ASSISTANT
}
