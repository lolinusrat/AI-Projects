package com.enterprise.gateway.provider.gemini;

import com.enterprise.gateway.common.error.ProviderMappingException;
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

/** Normalises Gemini responses into the gateway's model. */
public class GeminiResponseMapper {

    private final String providerId;

    public GeminiResponseMapper(String providerId) {
        this.providerId = providerId;
    }

    /** Maps a completed response. */
    public ChatResponse toChatResponse(GeminiWire.GenerateResponse wire, String requestedModel, Duration latency) {
        if (wire == null || wire.candidates() == null || wire.candidates().isEmpty()) {
            // Gemini returns an empty candidate list when its safety filters block a
            // prompt outright, with no error status. Reported as a content filter
            // rather than a mapping failure, because that is what happened.
            throw ProviderMappingException.response(providerId,
                    "response carried no candidates, which usually means the prompt was blocked", null);
        }
        GeminiWire.Candidate candidate = wire.candidates().get(0);

        return new ChatResponse(
                toContent(candidate),
                wire.modelVersion() == null ? requestedModel : wire.modelVersion(),
                providerId,
                toFinishReason(candidate.finishReason()),
                toUsage(wire.usageMetadata()),
                latency,
                wire.responseId(),
                Map.of());
    }

    private List<ContentPart> toContent(GeminiWire.Candidate candidate) {
        List<ContentPart> content = new ArrayList<>();
        if (candidate.content() == null || candidate.content().parts() == null) {
            return content;
        }
        for (GeminiWire.Part part : candidate.content().parts()) {
            if (part.text() != null && !part.text().isEmpty()) {
                content.add(new ContentPart.Text(part.text()));
            }
            if (part.functionCall() != null) {
                content.add(toToolCall(part.functionCall()));
            }
        }
        return content;
    }

    /**
     * Maps a function call, using its name as the call id.
     *
     * <p>Gemini issues no call identifiers, so an id has to be invented. Using
     * the function name makes the round trip work without any adapter-side
     * bookkeeping: whatever id the gateway hands out comes back on the tool
     * result, and this adapter needs exactly the name to build the
     * {@code functionResponse}. An invented UUID would have to be remembered
     * across a request boundary the gateway is deliberately stateless across.
     *
     * <p>The cost is that two parallel calls to the <em>same</em> function in one
     * turn share an id. Gemini does not distinguish them either, so no
     * information is lost that the provider had.
     */
    private ContentPart.ToolCall toToolCall(GeminiWire.FunctionCall call) {
        return new ContentPart.ToolCall(
                call.name(),
                call.name(),
                call.args() == null ? "{}" : call.args().toString());
    }

    /** Maps one streaming frame to normalised events. */
    public List<StreamChunk> toStreamEvents(GeminiWire.GenerateResponse frame) {
        List<StreamChunk> events = new ArrayList<>();
        if (frame == null || frame.candidates() == null || frame.candidates().isEmpty()) {
            return events;
        }
        GeminiWire.Candidate candidate = frame.candidates().get(0);
        if (candidate.content() == null || candidate.content().parts() == null) {
            return events;
        }
        int index = 0;
        for (GeminiWire.Part part : candidate.content().parts()) {
            if (part.text() != null && !part.text().isEmpty()) {
                events.add(StreamChunk.text(part.text()));
            }
            if (part.functionCall() != null) {
                // Gemini streams whole function calls rather than partial JSON, so a
                // single delta carries the complete arguments.
                events.add(StreamChunk.toolCall(new StreamChunk.ToolCallDelta(
                        index++, part.functionCall().name(), part.functionCall().name(),
                        part.functionCall().args() == null ? "{}" : part.functionCall().args().toString())));
            }
        }
        return events;
    }

    /** The finish reason on a streaming frame, if it carries one. */
    @Nullable
    public FinishReason terminalReason(GeminiWire.GenerateResponse frame) {
        if (frame == null || frame.candidates() == null || frame.candidates().isEmpty()) {
            return null;
        }
        String reason = frame.candidates().get(0).finishReason();
        return reason == null ? null : toFinishReason(reason);
    }

    /**
     * Normalises token usage.
     *
     * <p>Reasoning is <em>added</em> to the output total rather than recorded
     * within it: Gemini reports {@code thoughtsTokenCount} separately from
     * {@code candidatesTokenCount}, but bills both at the output rate, so the
     * gateway's convention of reasoning being a subset of output is restored
     * here by summing them.
     */
    public TokenUsage toUsage(@Nullable GeminiWire.UsageMetadata usage) {
        if (usage == null) {
            return TokenUsage.ZERO;
        }
        long input = value(usage.promptTokenCount());
        long reasoning = value(usage.thoughtsTokenCount());
        long output = value(usage.candidatesTokenCount()) + reasoning;
        long cached = Math.min(value(usage.cachedContentTokenCount()), input);

        return new TokenUsage(input, output, cached, 0, reasoning);
    }

    /** Maps the vendor's stop reason. */
    public FinishReason toFinishReason(@Nullable String reason) {
        if (reason == null) {
            return FinishReason.UNKNOWN;
        }
        return switch (reason) {
            case "STOP" -> FinishReason.STOP;
            case "MAX_TOKENS" -> FinishReason.LENGTH;
            case "SAFETY", "RECITATION", "BLOCKLIST", "PROHIBITED_CONTENT", "SPII" -> FinishReason.CONTENT_FILTER;
            default -> FinishReason.UNKNOWN;
        };
    }

    private static long value(@Nullable Integer boxed) {
        return boxed == null ? 0 : Math.max(boxed, 0);
    }
}
