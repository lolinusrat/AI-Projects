package com.enterprise.ai.api;

/**
 * Token accounting for a single model invocation.
 *
 * <p>{@code cachedInputTokens} is the subset of {@code inputTokens} that the
 * provider served from a prompt cache. Providers that do not report caching
 * leave it at zero, and the {@link com.enterprise.ai.cost.CostCalculator} then
 * simply prices every input token at the full rate.
 *
 * @param inputTokens       tokens consumed by the prompt
 * @param outputTokens      tokens produced by the model
 * @param cachedInputTokens portion of {@code inputTokens} served from cache
 */
public record TokenUsage(long inputTokens, long outputTokens, long cachedInputTokens) {

    public static final TokenUsage ZERO = new TokenUsage(0, 0, 0);

    public TokenUsage {
        if (inputTokens < 0 || outputTokens < 0 || cachedInputTokens < 0) {
            throw new IllegalArgumentException("token counts must not be negative");
        }
        if (cachedInputTokens > inputTokens) {
            throw new IllegalArgumentException(
                    "cachedInputTokens (" + cachedInputTokens + ") must not exceed inputTokens (" + inputTokens + ")");
        }
    }

    public static TokenUsage of(long inputTokens, long outputTokens) {
        return new TokenUsage(inputTokens, outputTokens, 0);
    }

    public long totalTokens() {
        return inputTokens + outputTokens;
    }

    /** Input tokens billed at the full (non-cached) rate. */
    public long billableInputTokens() {
        return inputTokens - cachedInputTokens;
    }

    public TokenUsage plus(TokenUsage other) {
        return new TokenUsage(
                inputTokens + other.inputTokens,
                outputTokens + other.outputTokens,
                cachedInputTokens + other.cachedInputTokens);
    }
}
