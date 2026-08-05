package com.enterprise.gateway.common.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * One event in a streamed response, in the gateway's single normalised event model.
 *
 * <p>The four vendors stream in four shapes. OpenAI sends SSE {@code data:}
 * frames of choice deltas terminated by a literal {@code [DONE]}, with usage
 * only if you asked for it up front. Anthropic sends named events —
 * {@code message_start}, {@code content_block_delta}, {@code message_delta},
 * {@code message_stop} — with input tokens on the first and output tokens on
 * the second to last. Gemini streams whole {@code GenerateContentResponse}
 * objects as a JSON array. Ollama streams newline-delimited JSON with a
 * {@code done} flag. All four collapse into this.
 *
 * <p>The contract a consumer can rely on, whichever provider served the request:
 * <ol>
 *   <li>exactly one {@link Type#MESSAGE_START},
 *   <li>zero or more {@link Type#TEXT_DELTA} and {@link Type#TOOL_CALL_DELTA},
 *   <li>exactly one terminal event — {@link Type#MESSAGE_COMPLETE} carrying the
 *       whole generation's usage and cost, or {@link Type#ERROR}.
 * </ol>
 *
 * <p>Carrying usage and cost on the terminal chunk is what keeps streamed calls
 * as accountable as blocking ones. A stream that only emits text leaves every
 * streaming feature invisible to chargeback — which is how an organisation ends
 * up unable to say what streaming costs it.
 *
 * @param type          which event this is
 * @param textDelta     incremental text, set only on {@link Type#TEXT_DELTA}
 * @param toolCallDelta incremental tool call, set only on {@link Type#TOOL_CALL_DELTA}
 * @param usage         whole-generation token accounting, set only on {@link Type#MESSAGE_COMPLETE}
 * @param cost          whole-generation priced spend, set only on {@link Type#MESSAGE_COMPLETE}
 * @param finishReason  why generation stopped, set only on {@link Type#MESSAGE_COMPLETE}
 * @param model         the provider-native model serving the stream, set on {@link Type#MESSAGE_START}
 * @param providerId    the provider serving the stream, set on {@link Type#MESSAGE_START}
 * @param errorCode     failure classification, set only on {@link Type#ERROR}
 * @param errorMessage  failure detail, set only on {@link Type#ERROR}
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record StreamChunk(
        Type type,
        @Nullable String textDelta,
        @Nullable ToolCallDelta toolCallDelta,
        @Nullable TokenUsage usage,
        @Nullable CostEstimate cost,
        @Nullable FinishReason finishReason,
        @Nullable String model,
        @Nullable String providerId,
        @Nullable String errorCode,
        @Nullable String errorMessage) {

    public StreamChunk {
        Objects.requireNonNull(type, "type must not be null");
    }

    public static StreamChunk start(String providerId, String model) {
        return new StreamChunk(Type.MESSAGE_START, null, null, null, null, null, model, providerId, null, null);
    }

    public static StreamChunk text(String delta) {
        return new StreamChunk(Type.TEXT_DELTA, delta, null, null, null, null, null, null, null, null);
    }

    public static StreamChunk toolCall(ToolCallDelta delta) {
        return new StreamChunk(Type.TOOL_CALL_DELTA, null, delta, null, null, null, null, null, null, null);
    }

    public static StreamChunk complete(TokenUsage usage, @Nullable CostEstimate cost, FinishReason finishReason) {
        return new StreamChunk(Type.MESSAGE_COMPLETE, null, null, usage, cost, finishReason, null, null, null, null);
    }

    public static StreamChunk error(String errorCode, String errorMessage) {
        return new StreamChunk(Type.ERROR, null, null, null, null, null, null, null, errorCode, errorMessage);
    }

    /** Whether this event ends the stream. */
    public boolean isTerminal() {
        return type == Type.MESSAGE_COMPLETE || type == Type.ERROR;
    }

    /** Returns a copy with cost attached, used when the terminal chunk is priced downstream of the adapter. */
    public StreamChunk withCost(CostEstimate priced) {
        return new StreamChunk(type, textDelta, toolCallDelta, usage, priced,
                finishReason, model, providerId, errorCode, errorMessage);
    }

    /** The normalised stream event types. */
    public enum Type {
        MESSAGE_START,
        TEXT_DELTA,
        TOOL_CALL_DELTA,
        MESSAGE_COMPLETE,
        ERROR
    }

    /**
     * A fragment of a tool call being assembled across events.
     *
     * <p>Providers stream tool arguments as partial JSON: an assembled call is
     * only valid once the stream ends. {@code index} identifies which of several
     * parallel calls the fragment belongs to, since OpenAI streams them
     * interleaved and identifies them by position rather than by id.
     *
     * @param index             position of the call in the message
     * @param id                call id, present only on the first fragment
     * @param name              tool name, present only on the first fragment
     * @param argumentsDelta    partial JSON to append to this call's arguments
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ToolCallDelta(
            int index,
            @Nullable String id,
            @Nullable String name,
            @Nullable String argumentsDelta) {
    }
}
