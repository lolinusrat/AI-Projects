package com.enterprise.gateway.provider.anthropic;

import com.enterprise.gateway.common.error.ProviderMappingException;
import com.enterprise.gateway.common.model.ChatResponse;
import com.enterprise.gateway.common.model.ContentPart;
import com.enterprise.gateway.common.model.FinishReason;
import com.enterprise.gateway.common.model.TokenUsage;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.lang.Nullable;

/**
 * Normalises Anthropic responses into the gateway's model.
 */
public class AnthropicResponseMapper {

    /**
     * Name of the synthetic tool used to emulate JSON-schema output.
     *
     * <p>Anthropic has no {@code response_format}, so a schema is expressed as a
     * forced tool call. On the way back, that tool's arguments are unwrapped into
     * ordinary text so the caller sees a JSON document, exactly as it would from
     * a provider with native schema support. The emulation is invisible above
     * this class — which is the whole point of it living here.
     */
    public static final String STRUCTURED_OUTPUT_TOOL = "__gateway_structured_output";

    private final String providerId;

    public AnthropicResponseMapper(String providerId) {
        this.providerId = providerId;
    }

    /** Maps a completed response. */
    public ChatResponse toChatResponse(AnthropicWire.MessageResponse wire, String requestedModel,
                                       Duration latency, boolean structuredOutput) {
        if (wire == null) {
            throw ProviderMappingException.response(providerId, "empty response body", null);
        }

        List<ContentPart> content = new ArrayList<>();
        if (wire.content() != null) {
            for (AnthropicWire.ContentBlock block : wire.content()) {
                if (block.type() == null) {
                    continue;
                }
                switch (block.type()) {
                    case "text" -> {
                        if (block.text() != null && !block.text().isEmpty()) {
                            content.add(new ContentPart.Text(block.text()));
                        }
                    }
                    case "tool_use" -> {
                        String arguments = block.input() == null ? "{}" : block.input().toString();
                        if (structuredOutput && STRUCTURED_OUTPUT_TOOL.equals(block.name())) {
                            // Unwrap the emulation: the schema-shaped arguments are the answer.
                            content.add(new ContentPart.Text(arguments));
                        } else {
                            content.add(new ContentPart.ToolCall(
                                    block.id() == null ? "call_" + System.nanoTime() : block.id(),
                                    block.name() == null ? "" : block.name(),
                                    arguments));
                        }
                    }
                    default -> {
                        // Thinking blocks and any block type added after this adapter was
                        // written. Skipped rather than failed: an unknown block is not a
                        // reason to discard a generation the caller already paid for.
                    }
                }
            }
        }

        FinishReason finishReason = toFinishReason(wire.stop_reason());
        if (structuredOutput && finishReason == FinishReason.TOOL_CALLS) {
            // The forced tool call was the answer, so the generation did in fact stop
            // normally. Reporting TOOL_CALLS would tell the caller to go execute a
            // tool that only exists inside this adapter.
            finishReason = FinishReason.STOP;
        }

        return new ChatResponse(
                content,
                wire.model() == null ? requestedModel : wire.model(),
                providerId,
                finishReason,
                toUsage(wire.usage()),
                latency,
                wire.id(),
                Map.of());
    }

    /**
     * Normalises token usage, folding cache reads into the input total.
     *
     * <p>The one mapping in this gateway where a rename would be actively wrong.
     * Anthropic reports {@code input_tokens} <em>excluding</em>
     * {@code cache_read_input_tokens}, whereas {@link TokenUsage} requires cached
     * tokens to be a subset of input tokens — the convention every other
     * provider already follows and the one the cost calculator assumes. Adding
     * them here is what makes an Anthropic request and an OpenAI request
     * comparable on a cost dashboard.
     */
    public TokenUsage toUsage(@Nullable AnthropicWire.Usage usage) {
        if (usage == null) {
            return TokenUsage.ZERO;
        }
        long uncachedInput = value(usage.input_tokens());
        long cacheRead = value(usage.cache_read_input_tokens());
        long cacheWrite = value(usage.cache_creation_input_tokens());

        return new TokenUsage(
                uncachedInput + cacheRead,
                value(usage.output_tokens()),
                cacheRead,
                cacheWrite,
                0);
    }

    /** Maps the vendor's stop reason. */
    public FinishReason toFinishReason(@Nullable String reason) {
        if (reason == null) {
            return FinishReason.UNKNOWN;
        }
        return switch (reason) {
            case "end_turn", "stop_sequence" -> FinishReason.STOP;
            case "max_tokens" -> FinishReason.LENGTH;
            case "tool_use" -> FinishReason.TOOL_CALLS;
            case "refusal" -> FinishReason.CONTENT_FILTER;
            default -> FinishReason.UNKNOWN;
        };
    }

    private static long value(@Nullable Integer boxed) {
        return boxed == null ? 0 : Math.max(boxed, 0);
    }
}
