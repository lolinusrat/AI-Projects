package com.enterprise.gateway.provider.ollama;

import com.enterprise.gateway.common.model.ChatResponse;
import com.enterprise.gateway.common.model.ContentPart;
import com.enterprise.gateway.common.model.FinishReason;
import com.enterprise.gateway.common.model.StreamChunk;
import com.enterprise.gateway.common.model.TokenUsage;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.lang.Nullable;

/** Normalises Ollama responses into the gateway's model. */
public class OllamaResponseMapper {

    private final String providerId;

    public OllamaResponseMapper(String providerId) {
        this.providerId = providerId;
    }

    /** Maps a completed response. */
    public ChatResponse toChatResponse(OllamaWire.ChatResponse wire, String requestedModel, Duration latency) {
        List<ContentPart> content = new ArrayList<>();
        if (wire != null && wire.message() != null) {
            if (wire.message().content() != null && !wire.message().content().isEmpty()) {
                content.add(new ContentPart.Text(wire.message().content()));
            }
            if (wire.message().tool_calls() != null) {
                int index = 0;
                for (OllamaWire.ToolCall call : wire.message().tool_calls()) {
                    content.add(toToolCall(call, index++));
                }
            }
        }

        return new ChatResponse(
                content,
                wire == null || wire.model() == null ? requestedModel : wire.model(),
                providerId,
                toFinishReason(wire == null ? null : wire.done_reason(), !content.isEmpty()),
                toUsage(wire),
                latency,
                null,
                Map.of());
    }

    /**
     * Maps a tool call, synthesising the id this API does not provide.
     *
     * <p>Position-based rather than name-based, unlike the Gemini adapter: Ollama
     * can emit several calls in one message and does distinguish them by
     * position, so a name-derived id would collide on parallel calls to the same
     * tool where the position-derived one does not.
     */
    private ContentPart.ToolCall toToolCall(OllamaWire.ToolCall call, int index) {
        String name = call.function() == null || call.function().name() == null
                ? "" : call.function().name();
        String arguments = call.function() == null || call.function().arguments() == null
                ? "{}" : call.function().arguments().toString();
        return new ContentPart.ToolCall("call_" + index + "_" + name, name, arguments);
    }

    /** Maps one streaming frame to normalised events. */
    public List<StreamChunk> toStreamEvents(OllamaWire.ChatResponse frame) {
        List<StreamChunk> events = new ArrayList<>();
        if (frame == null || frame.message() == null) {
            return events;
        }
        if (frame.message().content() != null && !frame.message().content().isEmpty()) {
            events.add(StreamChunk.text(frame.message().content()));
        }
        if (frame.message().tool_calls() != null) {
            int index = 0;
            for (OllamaWire.ToolCall call : frame.message().tool_calls()) {
                String name = call.function() == null ? null : call.function().name();
                String arguments = call.function() == null || call.function().arguments() == null
                        ? null : call.function().arguments().toString();
                // Whole calls, not partial JSON: Ollama emits a complete tool call in
                // a single frame rather than streaming its arguments.
                events.add(StreamChunk.toolCall(new StreamChunk.ToolCallDelta(
                        index, "call_" + index + "_" + name, name, arguments)));
                index++;
            }
        }
        return events;
    }

    /**
     * Normalises token usage.
     *
     * <p>{@code prompt_eval_count} is absent when a prompt was served entirely
     * from the KV cache — a self-hosted optimisation with no billing dimension.
     * It maps to zero input tokens rather than to cached tokens, because
     * reporting them as cached would imply a discounted rate on a deployment
     * that has no rate at all.
     */
    public TokenUsage toUsage(@Nullable OllamaWire.ChatResponse wire) {
        if (wire == null) {
            return TokenUsage.ZERO;
        }
        return TokenUsage.of(value(wire.prompt_eval_count()), value(wire.eval_count()));
    }

    /**
     * Maps the stop reason.
     *
     * <p>Ollama reports {@code done_reason} only sometimes. When it is absent the
     * reason is inferred from whether any content was produced, which is a
     * better answer than {@code UNKNOWN} for the common case of a normal
     * completion.
     */
    public FinishReason toFinishReason(@Nullable String reason, boolean producedContent) {
        if (reason == null) {
            return producedContent ? FinishReason.STOP : FinishReason.UNKNOWN;
        }
        return switch (reason) {
            case "stop" -> FinishReason.STOP;
            case "length" -> FinishReason.LENGTH;
            default -> FinishReason.UNKNOWN;
        };
    }

    private static long value(@Nullable Integer boxed) {
        return boxed == null ? 0 : Math.max(boxed, 0);
    }
}
