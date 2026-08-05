package com.enterprise.gateway.common.model;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * What the gateway returns to the Runtime Service.
 *
 * <p>This is a {@link ChatResponse} plus everything only the gateway knows:
 * what the request cost, which profile it came in under, how many providers
 * were tried, and what happened on each. The Runtime Service reports these
 * onward to budgets and audit without ever seeing a vendor payload.
 *
 * @param requestId    the caller's request id, echoed back
 * @param content      the model's output parts
 * @param modelProfile the logical model the caller asked for
 * @param providerId   the provider that ultimately served the request
 * @param deploymentId the deployment that served it
 * @param model        the provider-native model that served it
 * @param finishReason why generation stopped
 * @param usage        normalised token accounting
 * @param cost         priced spend, from the gateway's catalog
 * @param latency      total gateway-observed duration, including failed attempts and waiting
 * @param attempts     how many provider calls were made, including retries and failover
 * @param routingTrail every attempt in order, for diagnosis
 * @param metadata     detail worth carrying on the trace
 */
public record InferenceResponse(
        String requestId,
        List<ContentPart> content,
        String modelProfile,
        String providerId,
        String deploymentId,
        String model,
        FinishReason finishReason,
        TokenUsage usage,
        CostEstimate cost,
        Duration latency,
        int attempts,
        List<RoutingAttempt> routingTrail,
        Map<String, String> metadata) {

    public InferenceResponse {
        Objects.requireNonNull(requestId, "requestId must not be null");
        content = content == null ? List.of() : List.copyOf(content);
        finishReason = finishReason == null ? FinishReason.UNKNOWN : finishReason;
        usage = usage == null ? TokenUsage.ZERO : usage;
        latency = latency == null ? Duration.ZERO : latency;
        routingTrail = routingTrail == null ? List.of() : List.copyOf(routingTrail);
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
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

    public List<ContentPart.ToolCall> toolCalls() {
        return content.stream()
                .filter(ContentPart.ToolCall.class::isInstance)
                .map(ContentPart.ToolCall.class::cast)
                .toList();
    }

    /** Whether the request was served by something other than the profile's first choice. */
    public boolean failedOver() {
        return routingTrail.stream().anyMatch(a -> a.outcome() != RoutingAttempt.Outcome.SUCCESS);
    }

    @Override
    public String toString() {
        return "InferenceResponse[id=" + requestId + ", profile=" + modelProfile
                + ", provider=" + providerId + ", model=" + model
                + ", tokens=" + usage.totalTokens() + ", cost=" + cost.totalCost()
                + ", latencyMs=" + latency.toMillis() + ", attempts=" + attempts + "]";
    }

    /** Builds a gateway response from an adapter response, adding what the adapter could not know. */
    public static Builder from(ChatResponse chat) {
        return new Builder()
                .content(chat.content())
                .providerId(chat.providerId())
                .model(chat.model())
                .finishReason(chat.finishReason())
                .usage(chat.usage());
    }

    /** Fluent builder for {@link InferenceResponse}. */
    public static final class Builder {

        private String requestId;
        private List<ContentPart> content = List.of();
        private String modelProfile;
        private String providerId;
        private String deploymentId;
        private String model;
        private FinishReason finishReason;
        private TokenUsage usage;
        private CostEstimate cost;
        private Duration latency;
        private int attempts = 1;
        private List<RoutingAttempt> routingTrail = List.of();
        private Map<String, String> metadata = Map.of();

        public Builder requestId(String v) { this.requestId = v; return this; }
        public Builder content(List<ContentPart> v) { this.content = v; return this; }
        public Builder modelProfile(String v) { this.modelProfile = v; return this; }
        public Builder providerId(String v) { this.providerId = v; return this; }
        public Builder deploymentId(String v) { this.deploymentId = v; return this; }
        public Builder model(String v) { this.model = v; return this; }
        public Builder finishReason(FinishReason v) { this.finishReason = v; return this; }
        public Builder usage(TokenUsage v) { this.usage = v; return this; }
        public Builder cost(@Nullable CostEstimate v) { this.cost = v; return this; }
        public Builder latency(Duration v) { this.latency = v; return this; }
        public Builder attempts(int v) { this.attempts = v; return this; }
        public Builder routingTrail(List<RoutingAttempt> v) { this.routingTrail = v; return this; }
        public Builder metadata(Map<String, String> v) { this.metadata = v; return this; }

        public InferenceResponse build() {
            CostEstimate resolved = cost != null ? cost
                    : CostEstimate.unpriced(providerId == null ? "unknown" : providerId,
                            model == null ? "unknown" : model, "USD");
            return new InferenceResponse(requestId, content, modelProfile, providerId, deploymentId,
                    model, finishReason, usage, resolved, latency, attempts, routingTrail, metadata);
        }
    }
}
