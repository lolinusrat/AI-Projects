package com.enterprise.ai.runtime.common.inference;

import com.enterprise.ai.runtime.common.model.Cost;
import com.enterprise.ai.runtime.common.model.FinishReason;
import com.enterprise.ai.runtime.common.model.TokenUsage;
import java.util.Map;
import java.util.Objects;

/**
 * What the Model Gateway returned for one completed inference call.
 *
 * <p>Provider and model arrive as opaque strings for recording, never as inputs
 * to a decision. Nothing downstream branches on them; the moment something did,
 * this service would have acquired provider knowledge and the gateway boundary
 * would be fiction.
 *
 * @param content        generated text
 * @param structuredJson opaque JSON when the gateway enforced a response schema
 * @param provider       which provider served it
 * @param model          which model served it
 * @param usage          token accounting
 * @param cost           money, priced by the gateway's catalog
 * @param finishReason   why generation stopped
 * @param metadata       bounded diagnostic annotations from the gateway
 */
public record InferenceResult(
        String content,
        String structuredJson,
        String provider,
        String model,
        TokenUsage usage,
        Cost cost,
        FinishReason finishReason,
        Map<String, String> metadata) {

    public InferenceResult {
        Objects.requireNonNull(content, "content");
        usage = usage == null ? TokenUsage.ZERO : usage;
        cost = cost == null ? Cost.ZERO_USD : cost;
        finishReason = finishReason == null ? FinishReason.UNKNOWN : finishReason;
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }
}
