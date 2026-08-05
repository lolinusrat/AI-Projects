package com.enterprise.gateway.common.model;

/**
 * Token accounting for a single provider invocation, normalised across vendors.
 *
 * <p>Providers disagree about what they report and how they nest it. OpenAI
 * reports {@code prompt_tokens} with a {@code cached_tokens} breakdown and
 * counts reasoning inside {@code completion_tokens}; Anthropic reports cache
 * reads and cache writes as separate fields <em>alongside</em>
 * {@code input_tokens} rather than within it; Gemini reports a total and a
 * candidate count. This record is the shape everything is mapped onto, and the
 * invariants below are what make cross-provider cost comparison meaningful.
 *
 * <p>Two invariants matter for billing:
 * <ul>
 *   <li>{@code cachedInputTokens} is a <em>subset</em> of {@code inputTokens},
 *       never an addition to it. An adapter whose vendor reports them separately
 *       must fold them in before constructing this.
 *   <li>{@code reasoningTokens} is a <em>subset</em> of {@code outputTokens}.
 *       Reasoning is billed at the output rate, so double-counting it inflates
 *       every chargeback report that consumes this.
 * </ul>
 *
 * @param inputTokens       tokens consumed by the prompt, including any served from cache
 * @param outputTokens      tokens produced by the model, including reasoning
 * @param cachedInputTokens portion of {@code inputTokens} the provider served from a prompt cache
 * @param cacheWriteTokens  tokens written into a prompt cache; billed at a premium where supported
 * @param reasoningTokens   portion of {@code outputTokens} spent on hidden reasoning
 */
public record TokenUsage(
        long inputTokens,
        long outputTokens,
        long cachedInputTokens,
        long cacheWriteTokens,
        long reasoningTokens) {

    public static final TokenUsage ZERO = new TokenUsage(0, 0, 0, 0, 0);

    public TokenUsage {
        if (inputTokens < 0 || outputTokens < 0 || cachedInputTokens < 0
                || cacheWriteTokens < 0 || reasoningTokens < 0) {
            throw new IllegalArgumentException("token counts must not be negative");
        }
        if (cachedInputTokens > inputTokens) {
            throw new IllegalArgumentException(
                    "cachedInputTokens (" + cachedInputTokens + ") must not exceed inputTokens (" + inputTokens + ")");
        }
        if (reasoningTokens > outputTokens) {
            throw new IllegalArgumentException(
                    "reasoningTokens (" + reasoningTokens + ") must not exceed outputTokens (" + outputTokens + ")");
        }
    }

    public static TokenUsage of(long inputTokens, long outputTokens) {
        return new TokenUsage(inputTokens, outputTokens, 0, 0, 0);
    }

    public static TokenUsage cached(long inputTokens, long outputTokens, long cachedInputTokens) {
        return new TokenUsage(inputTokens, outputTokens, cachedInputTokens, 0, 0);
    }

    public long totalTokens() {
        return inputTokens + outputTokens;
    }

    /** Input tokens billed at the full, non-cached rate. */
    public long billableInputTokens() {
        return inputTokens - cachedInputTokens;
    }

    /** Sums two usages, for aggregating retried or fanned-out attempts. */
    public TokenUsage plus(TokenUsage other) {
        return new TokenUsage(
                inputTokens + other.inputTokens,
                outputTokens + other.outputTokens,
                cachedInputTokens + other.cachedInputTokens,
                cacheWriteTokens + other.cacheWriteTokens,
                reasoningTokens + other.reasoningTokens);
    }
}
