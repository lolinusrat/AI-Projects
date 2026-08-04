package com.enterprise.ai.api;

import org.springframework.lang.Nullable;

/**
 * One element of a streamed response.
 *
 * <p>A stream emits zero or more {@link #delta} chunks carrying incremental
 * text, followed by exactly one terminal chunk. Only the terminal chunk carries
 * {@link #usage} and {@link #cost} — the platform reports those once, when the
 * generation is complete.
 *
 * <p>Carrying cost on the stream is what keeps streamed calls as accountable as
 * blocking ones. An SDK that only exposes text deltas leaves every streaming
 * feature invisible to chargeback, which is how "we don't know what streaming
 * costs us" happens.
 *
 * @param text         incremental text; empty on the terminal chunk
 * @param usage        token accounting, present only on the terminal chunk
 * @param cost         estimated spend, present only on the terminal chunk
 * @param finishReason why generation stopped, present only on the terminal chunk
 * @param last         whether this is the terminal chunk
 */
public record StreamChunk(
        String text,
        @Nullable TokenUsage usage,
        @Nullable CostEstimate cost,
        @Nullable FinishReason finishReason,
        boolean last) {

    /** An incremental text chunk. */
    public static StreamChunk delta(String text) {
        return new StreamChunk(text, null, null, null, false);
    }

    /** The final chunk, carrying the accounting for the whole generation. */
    public static StreamChunk terminal(TokenUsage usage, CostEstimate cost, FinishReason finishReason) {
        return new StreamChunk("", usage, cost, finishReason, true);
    }
}
