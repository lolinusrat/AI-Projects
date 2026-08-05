package com.enterprise.gateway.common.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * The nesting invariants are what make cross-provider cost comparison
 * meaningful, so they are enforced by the constructor rather than documented
 * and hoped for.
 */
class TokenUsageTest {

    @Test
    @DisplayName("cached input tokens are a subset of input tokens, not an addition")
    void cachedTokensAreASubset() {
        TokenUsage usage = TokenUsage.cached(1000, 200, 800);

        assertThat(usage.inputTokens()).isEqualTo(1000);
        assertThat(usage.billableInputTokens()).isEqualTo(200);
        assertThat(usage.totalTokens()).isEqualTo(1200);
    }

    @Test
    @DisplayName("rejects cached tokens exceeding input tokens")
    void rejectsImpossibleCacheCount() {
        assertThatThrownBy(() -> new TokenUsage(100, 50, 200, 0, 0))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("cachedInputTokens");
    }

    @Test
    @DisplayName("rejects reasoning tokens exceeding output tokens")
    void rejectsImpossibleReasoningCount() {
        assertThatThrownBy(() -> new TokenUsage(100, 50, 0, 0, 80))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("reasoningTokens");
    }

    @Test
    @DisplayName("rejects negative counts")
    void rejectsNegatives() {
        assertThatThrownBy(() -> new TokenUsage(-1, 0, 0, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    @DisplayName("reasoning tokens are counted inside output tokens, not alongside")
    void reasoningIsInsideOutput() {
        TokenUsage usage = new TokenUsage(100, 500, 0, 0, 400);

        // If reasoning were additive the total would be 1000. Pricing multiplies
        // outputTokens by the output rate exactly once, so it must not be.
        assertThat(usage.totalTokens()).isEqualTo(600);
    }

    @Test
    @DisplayName("summing usages preserves every dimension")
    void sumsAcrossAttempts() {
        TokenUsage first = new TokenUsage(100, 50, 20, 10, 5);
        TokenUsage second = new TokenUsage(200, 80, 40, 0, 10);

        TokenUsage total = first.plus(second);

        assertThat(total.inputTokens()).isEqualTo(300);
        assertThat(total.outputTokens()).isEqualTo(130);
        assertThat(total.cachedInputTokens()).isEqualTo(60);
        assertThat(total.cacheWriteTokens()).isEqualTo(10);
        assertThat(total.reasoningTokens()).isEqualTo(15);
    }
}
