package com.enterprise.ai.runtime.common.model;

import java.util.Map;

/**
 * One element of a streamed response.
 *
 * <p>Sealed, because the edge has to render every variant onto the wire and a
 * new variant must not be able to slip through as a silently ignored default.
 *
 * <p>The {@link Terminal} chunk is the reason streaming stays governable. Tokens
 * are already spent by the time the last delta arrives, so a stream that carries
 * only text leaves every streamed call invisible to chargeback. Every stream
 * that completes normally ends with exactly one terminal chunk carrying usage
 * and cost, and a streamed call is metered exactly like a blocking one.
 */
public sealed interface StreamChunk {

    /**
     * Incremental generated text.
     *
     * @param text the fragment; never null, may be empty
     */
    record Delta(String text) implements StreamChunk {

        public Delta {
            text = text == null ? "" : text;
        }
    }

    /**
     * The terminal chunk, carrying everything the accounting path needs.
     *
     * @param usage        token accounting for the whole stream
     * @param cost         money for the whole stream
     * @param finishReason why generation stopped
     * @param provider     provider the gateway selected
     * @param model        model the gateway selected
     * @param metadata     bounded diagnostic annotations
     */
    record Terminal(
            TokenUsage usage,
            Cost cost,
            FinishReason finishReason,
            String provider,
            String model,
            Map<String, String> metadata) implements StreamChunk {

        public Terminal {
            usage = usage == null ? TokenUsage.ZERO : usage;
            cost = cost == null ? Cost.ZERO_USD : cost;
            finishReason = finishReason == null ? FinishReason.UNKNOWN : finishReason;
            metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
        }

        public static Terminal empty() {
            return new Terminal(TokenUsage.ZERO, Cost.ZERO_USD, FinishReason.UNKNOWN, null, null, Map.of());
        }
    }
}
