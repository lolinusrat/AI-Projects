package com.enterprise.ai.runtime.inference.gateway;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.inference.InferenceResult;
import com.enterprise.ai.runtime.common.model.Cost;
import com.enterprise.ai.runtime.common.model.FinishReason;
import com.enterprise.ai.runtime.common.model.Message;
import com.enterprise.ai.runtime.common.model.StreamChunk;
import com.enterprise.ai.runtime.common.model.TokenUsage;
import com.enterprise.ai.runtime.common.policy.ModelProfile;
import com.enterprise.ai.runtime.common.prompt.ComposedPrompt;
import com.fasterxml.jackson.databind.JsonNode;
import java.math.BigDecimal;
import java.util.Map;

/**
 * Translates between the runtime's domain model and the gateway's wire types.
 *
 * <p>A separate class rather than private methods, because this is where clamping
 * happens. The profile's ceilings are applied on the way out — a caller asking
 * for 100,000 output tokens against a profile capped at 4,096 gets 4,096, and
 * the enforcement lives in one testable place rather than being assumed to have
 * happened somewhere upstream.
 */
public final class GatewayMapper {

    /**
     * Builds the gateway request for a prepared execution context.
     *
     * @param context a request that has passed every pre-inference stage
     * @param stream  whether to request a streamed response
     */
    public GatewayProtocol.InferenceRequest toRequest(ExecutionContext context, boolean stream) {
        ComposedPrompt prompt = context.requireComposedPrompt();
        ModelProfile profile = context.requirePolicies().modelProfile();

        return new GatewayProtocol.InferenceRequest(
                profile.name(),
                prompt.system(),
                prompt.messages().stream()
                        .map(message -> new GatewayProtocol.WireMessage(
                                message.role().name(), message.content()))
                        .toList(),
                profile.effectiveMaxOutputTokens(context.invocation().maxOutputTokens()),
                profile.effectiveTemperature(context.invocation().temperature()),
                // Only forward a schema the profile can actually enforce. Sending
                // one to a profile without constrained decoding would produce a
                // response that merely looks structured, which is worse than an
                // honest refusal to promise it.
                profile.structuredOutputSupported() ? context.invocation().responseSchema() : null,
                stream,
                context.asAttributes());
    }

    /** Builds a request against a different profile, for routing fallback. */
    public GatewayProtocol.InferenceRequest withProfile(GatewayProtocol.InferenceRequest request,
                                                        String profile) {
        return new GatewayProtocol.InferenceRequest(profile, request.system(), request.messages(),
                request.maxOutputTokens(), request.temperature(), request.responseSchema(),
                request.stream(), request.attributes());
    }

    /** Maps a completed gateway response into the runtime's result type. */
    public InferenceResult toResult(GatewayProtocol.InferenceResponse response) {
        return new InferenceResult(
                response.content() == null ? "" : response.content(),
                toRawJson(response.structured()),
                response.provider(),
                response.model(),
                toUsage(response.usage()),
                toCost(response.cost()),
                FinishReason.parse(response.finishReason()),
                response.metadata() == null ? Map.of() : response.metadata());
    }

    /** Maps a terminal stream event into the terminal chunk. */
    public StreamChunk.Terminal toTerminal(GatewayProtocol.StreamEvent event) {
        return new StreamChunk.Terminal(
                toUsage(event.usage()),
                toCost(event.cost()),
                FinishReason.parse(event.finishReason()),
                event.provider(),
                event.model(),
                Map.of());
    }

    public TokenUsage toUsage(GatewayProtocol.WireUsage usage) {
        if (usage == null) {
            return TokenUsage.ZERO;
        }
        return new TokenUsage(usage.inputTokens(), usage.outputTokens(), usage.cachedInputTokens());
    }

    /**
     * Maps cost, tolerating a gateway that omits or malforms it.
     *
     * <p>An unparseable cost yields zero rather than an exception. The answer has
     * already been generated and paid for; refusing to return it because a
     * decimal string was malformed would lose the response <em>and</em> the
     * accounting, rather than just the accounting.
     */
    public Cost toCost(GatewayProtocol.WireCost cost) {
        if (cost == null) {
            return Cost.ZERO_USD;
        }
        try {
            return new Cost(
                    new BigDecimal(cost.inputCost() == null ? "0" : cost.inputCost()),
                    new BigDecimal(cost.outputCost() == null ? "0" : cost.outputCost()),
                    cost.currency() == null ? "USD" : cost.currency());
        } catch (NumberFormatException e) {
            return Cost.ZERO_USD;
        }
    }

    /** Renders a parsed JSON node back to raw text, which is how the runtime carries it. */
    public String toRawJson(JsonNode node) {
        return node == null || node.isNull() ? null : node.toString();
    }

    /** Convenience for tests and for agent paths that construct turns directly. */
    public GatewayProtocol.WireMessage toWireMessage(Message message) {
        return new GatewayProtocol.WireMessage(message.role().name(), message.content());
    }
}
