package com.enterprise.gateway.common.model;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * What a provider adapter returns: the model's output, normalised, and nothing else.
 *
 * <p>Note what is <em>absent</em>. There is no cost, no routing trail and no
 * attempt count, because an adapter knows none of those things. An adapter
 * knows what it sent, what came back and how long it took; pricing lives in the
 * catalog and routing history lives in the router. Keeping them out of this
 * record is what stops each of the seven adapters from growing its own opinion
 * about how a token is priced.
 *
 * <p>{@link InferenceResponse} is the gateway-level result built from this one.
 *
 * @param content       the model's output parts, including any tool calls it chose
 * @param model         the provider-native model that actually served the request
 * @param providerId    the provider that served it
 * @param finishReason  why generation stopped
 * @param usage         normalised token accounting
 * @param latency       wall-clock duration of the provider call
 * @param providerRequestId the vendor's own request id, for support escalations
 * @param metadata      adapter-specific detail worth keeping on the trace, never on a metric tag
 */
public record ChatResponse(
        List<ContentPart> content,
        String model,
        String providerId,
        FinishReason finishReason,
        TokenUsage usage,
        Duration latency,
        @Nullable String providerRequestId,
        Map<String, String> metadata) {

    public ChatResponse {
        content = content == null ? List.of() : List.copyOf(content);
        Objects.requireNonNull(model, "model must not be null");
        Objects.requireNonNull(providerId, "providerId must not be null");
        finishReason = finishReason == null ? FinishReason.UNKNOWN : finishReason;
        usage = usage == null ? TokenUsage.ZERO : usage;
        latency = latency == null ? Duration.ZERO : latency;
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }

    public static ChatResponse text(String providerId, String model, String text,
                                    FinishReason finishReason, TokenUsage usage, Duration latency) {
        return new ChatResponse(List.of(new ContentPart.Text(text)), model, providerId,
                finishReason, usage, latency, null, Map.of());
    }

    /** The text parts concatenated. */
    public String text() {
        StringBuilder sb = new StringBuilder();
        for (ContentPart part : content) {
            if (part instanceof ContentPart.Text t) {
                sb.append(t.text());
            }
        }
        return sb.toString();
    }

    /** The tool calls the model chose, empty if it answered directly. */
    public List<ContentPart.ToolCall> toolCalls() {
        return content.stream()
                .filter(ContentPart.ToolCall.class::isInstance)
                .map(ContentPart.ToolCall.class::cast)
                .toList();
    }
}
