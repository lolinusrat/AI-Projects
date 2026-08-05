package com.enterprise.gateway.provider.openai;

import com.enterprise.gateway.common.error.ProviderMappingException;
import com.enterprise.gateway.common.model.ChatResponse;
import com.enterprise.gateway.common.model.ContentPart;
import com.enterprise.gateway.common.model.EmbeddingResponse;
import com.enterprise.gateway.common.model.FinishReason;
import com.enterprise.gateway.common.model.StreamChunk;
import com.enterprise.gateway.common.model.TokenUsage;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import org.springframework.lang.Nullable;

/**
 * Normalises OpenAI responses into the gateway's model.
 *
 * <p>Shared with the Azure OpenAI and vLLM adapters.
 */
public class OpenAIResponseMapper {

    private final String providerId;

    public OpenAIResponseMapper(String providerId) {
        this.providerId = providerId;
    }

    /** Maps a completed chat response. */
    public ChatResponse toChatResponse(OpenAIWire.ChatResponse wire, String requestedModel, Duration latency) {
        if (wire == null || wire.choices() == null || wire.choices().isEmpty()) {
            throw ProviderMappingException.response(providerId, "response carried no choices", null);
        }
        OpenAIWire.Choice choice = wire.choices().get(0);
        OpenAIWire.ResponseMessage message = choice.message();

        List<ContentPart> content = new ArrayList<>();
        if (message != null && message.content() != null && !message.content().isEmpty()) {
            content.add(new ContentPart.Text(message.content()));
        }
        if (message != null && message.tool_calls() != null) {
            for (OpenAIWire.ToolCall call : message.tool_calls()) {
                content.add(toToolCall(call));
            }
        }

        return new ChatResponse(
                content,
                wire.model() == null ? requestedModel : wire.model(),
                providerId,
                toFinishReason(choice.finish_reason()),
                toUsage(wire.usage()),
                latency,
                wire.id(),
                Map.of());
    }

    /** Maps an embedding response. */
    public EmbeddingResponse toEmbeddingResponse(OpenAIWire.EmbeddingResponse wire, String requestId,
                                                 String modelProfile, String requestedModel, Duration latency) {
        if (wire == null || wire.data() == null) {
            throw ProviderMappingException.response(providerId, "embedding response carried no data", null);
        }
        // Sorted by index rather than trusted in arrival order. The vendor documents
        // that results may be returned out of order, and a caller that has to
        // re-sort is a caller for whom the neutral response achieved nothing.
        List<float[]> vectors = wire.data().stream()
                .sorted(Comparator.comparingInt(OpenAIWire.EmbeddingData::index))
                .map(data -> data.embedding() == null ? new float[0] : data.embedding())
                .toList();

        return new EmbeddingResponse(requestId, vectors, modelProfile, providerId,
                wire.model() == null ? requestedModel : wire.model(),
                toUsage(wire.usage()), null, latency);
    }

    /**
     * Maps one streaming frame to zero or more normalised events.
     *
     * <p>Zero is common and correct: OpenAI emits a first frame carrying only the
     * assistant role, and a last frame carrying only usage. Neither has anything
     * a consumer should see, and forwarding empty text deltas for them would
     * make every consumer filter them out.
     */
    public List<StreamChunk> toStreamEvents(OpenAIWire.ChatChunk chunk) {
        List<StreamChunk> events = new ArrayList<>();
        if (chunk == null) {
            return events;
        }

        if (chunk.choices() != null && !chunk.choices().isEmpty()) {
            OpenAIWire.ChunkChoice choice = chunk.choices().get(0);
            OpenAIWire.Delta delta = choice.delta();

            if (delta != null && delta.content() != null && !delta.content().isEmpty()) {
                events.add(StreamChunk.text(delta.content()));
            }
            if (delta != null && delta.tool_calls() != null) {
                for (OpenAIWire.ToolCall call : delta.tool_calls()) {
                    events.add(StreamChunk.toolCall(new StreamChunk.ToolCallDelta(
                            call.index() == null ? 0 : call.index(),
                            call.id(),
                            call.function() == null ? null : call.function().name(),
                            call.function() == null ? null : call.function().arguments())));
                }
            }
        }
        return events;
    }

    /** The finish reason on a streaming frame, if it carries one. */
    @Nullable
    public FinishReason terminalReason(OpenAIWire.ChatChunk chunk) {
        if (chunk == null || chunk.choices() == null || chunk.choices().isEmpty()) {
            return null;
        }
        String reason = chunk.choices().get(0).finish_reason();
        return reason == null ? null : toFinishReason(reason);
    }

    /**
     * Normalises token usage.
     *
     * <p>OpenAI already nests cached and reasoning tokens inside the prompt and
     * completion totals, matching {@code TokenUsage}'s invariants, so this is a
     * rename. The values are clamped anyway: a vendor bug reporting more cached
     * tokens than prompt tokens would otherwise throw inside the mapper and turn
     * a successful generation into a failed request.
     */
    public TokenUsage toUsage(@Nullable OpenAIWire.Usage usage) {
        if (usage == null) {
            return TokenUsage.ZERO;
        }
        long input = value(usage.prompt_tokens());
        long output = value(usage.completion_tokens());
        long cached = usage.prompt_tokens_details() == null ? 0
                : value(usage.prompt_tokens_details().cached_tokens());
        long reasoning = usage.completion_tokens_details() == null ? 0
                : value(usage.completion_tokens_details().reasoning_tokens());

        return new TokenUsage(input, output, Math.min(cached, input), 0, Math.min(reasoning, output));
    }

    /** Maps the vendor's stop reason. */
    public FinishReason toFinishReason(@Nullable String reason) {
        if (reason == null) {
            return FinishReason.UNKNOWN;
        }
        return switch (reason) {
            case "stop", "end_turn" -> FinishReason.STOP;
            case "length", "max_tokens" -> FinishReason.LENGTH;
            case "tool_calls", "function_call" -> FinishReason.TOOL_CALLS;
            case "content_filter" -> FinishReason.CONTENT_FILTER;
            default -> FinishReason.UNKNOWN;
        };
    }

    private ContentPart.ToolCall toToolCall(OpenAIWire.ToolCall call) {
        String name = call.function() == null ? "" : call.function().name();
        String arguments = call.function() == null ? "{}" : call.function().arguments();
        return new ContentPart.ToolCall(
                call.id() == null ? "call_" + System.nanoTime() : call.id(),
                name == null ? "" : name,
                arguments);
    }

    private static long value(@Nullable Integer boxed) {
        return boxed == null ? 0 : Math.max(boxed, 0);
    }
}
