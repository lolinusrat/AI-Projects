package com.enterprise.ai.runtime.common.model;

/**
 * Token accounting for one inference call, as reported by the Model Gateway.
 *
 * <p>The runtime does not count tokens itself. Tokenisation is provider-specific
 * and the gateway is the component that holds provider knowledge; a second,
 * independent estimate here would drift from the figure the vendor actually
 * bills and would give two different answers to the same chargeback question.
 *
 * @param inputTokens       tokens in the composed prompt
 * @param outputTokens      tokens generated
 * @param cachedInputTokens subset of {@code inputTokens} served from the
 *                          provider's own prompt cache, billed at a lower rate
 */
public record TokenUsage(long inputTokens, long outputTokens, long cachedInputTokens) {

    public static final TokenUsage ZERO = new TokenUsage(0, 0, 0);

    public TokenUsage {
        if (inputTokens < 0 || outputTokens < 0 || cachedInputTokens < 0) {
            throw new IllegalArgumentException("token counts cannot be negative");
        }
        // Clamp rather than reject: a gateway bug reporting more cached tokens
        // than input tokens should not fail a request that already succeeded.
        cachedInputTokens = Math.min(cachedInputTokens, inputTokens);
    }

    public long totalTokens() {
        return inputTokens + outputTokens;
    }

    /** Sums two usages, for stages that make more than one gateway call. */
    public TokenUsage plus(TokenUsage other) {
        if (other == null) {
            return this;
        }
        return new TokenUsage(
                inputTokens + other.inputTokens,
                outputTokens + other.outputTokens,
                cachedInputTokens + other.cachedInputTokens);
    }
}
