package com.enterprise.gateway.common.model;

import java.time.Duration;
import java.util.List;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * The tools a model chose to call.
 *
 * <p>{@code toolCalls} may be empty even for a {@link ToolRequest}: a model
 * asked to pick a tool can decline and answer in prose, and providers differ on
 * whether they enforce {@link ToolChoice.Mode#REQUIRED} strictly. The gateway
 * reports what happened rather than manufacturing a call, and {@code text}
 * carries whatever the model said instead. A caller that requires a tool call
 * should check {@link #chose()}.
 *
 * @param requestId    the caller's request id, echoed back
 * @param toolCalls    the calls the model chose, in order
 * @param text         prose the model produced, usually empty when it chose a tool
 * @param finishReason why generation stopped
 * @param providerId   the provider that served the request
 * @param model        the provider-native model that served it
 * @param usage        normalised token accounting
 * @param cost         priced spend
 * @param latency      gateway-observed duration
 */
public record ToolResponse(
        String requestId,
        List<ContentPart.ToolCall> toolCalls,
        String text,
        FinishReason finishReason,
        String providerId,
        String model,
        TokenUsage usage,
        @Nullable CostEstimate cost,
        Duration latency) {

    public ToolResponse {
        Objects.requireNonNull(requestId, "requestId must not be null");
        toolCalls = toolCalls == null ? List.of() : List.copyOf(toolCalls);
        text = text == null ? "" : text;
        finishReason = finishReason == null ? FinishReason.UNKNOWN : finishReason;
        usage = usage == null ? TokenUsage.ZERO : usage;
        latency = latency == null ? Duration.ZERO : latency;
    }

    /** Whether the model actually selected a tool. */
    public boolean chose() {
        return !toolCalls.isEmpty();
    }

    /** Projects a gateway response onto the tool-shaped view. */
    public static ToolResponse from(InferenceResponse response) {
        return new ToolResponse(
                response.requestId(),
                response.toolCalls(),
                response.text(),
                response.finishReason(),
                response.providerId(),
                response.model(),
                response.usage(),
                response.cost(),
                response.latency());
    }
}
