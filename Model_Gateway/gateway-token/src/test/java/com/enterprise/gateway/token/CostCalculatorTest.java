package com.enterprise.gateway.token;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.gateway.common.model.CostEstimate;
import com.enterprise.gateway.common.model.TokenUsage;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CostCalculatorTest {

    private PriceCatalog catalog;
    private CostCalculator calculator;

    @BeforeEach
    void setUp() {
        catalog = new PriceCatalog();
        catalog.put(new ModelPrice("anthropic", "claude-sonnet-5",
                new BigDecimal("3.00"), new BigDecimal("15.00"),
                new BigDecimal("0.30"), new BigDecimal("3.75"), "USD"));
        calculator = new CostCalculator(catalog);
    }

    @Test
    @DisplayName("prices input and output at their separate rates")
    void pricesInputAndOutput() {
        CostEstimate cost = calculator.calculate("anthropic", "claude-sonnet-5",
                TokenUsage.of(1_000_000, 1_000_000));

        assertThat(cost.inputCost()).isEqualByComparingTo("3.00");
        assertThat(cost.outputCost()).isEqualByComparingTo("15.00");
        assertThat(cost.totalCost()).isEqualByComparingTo("18.00");
    }

    @Test
    @DisplayName("cache reads are billed at the discounted rate, not the full one")
    void discountsCachedInput() {
        // 1M input of which 900k came from cache: 100k at 3.00/M plus 900k at 0.30/M.
        CostEstimate cost = calculator.calculate("anthropic", "claude-sonnet-5",
                TokenUsage.cached(1_000_000, 0, 900_000));

        assertThat(cost.inputCost()).isEqualByComparingTo("0.57");
    }

    @Test
    @DisplayName("cache writes are charged on top of input, not instead of it")
    void chargesCacheWritesAdditionally() {
        TokenUsage usage = new TokenUsage(1_000_000, 0, 0, 1_000_000, 0);

        CostEstimate cost = calculator.calculate("anthropic", "claude-sonnet-5", usage);

        assertThat(cost.inputCost()).isEqualByComparingTo("3.00");
        assertThat(cost.cacheCost()).isEqualByComparingTo("3.75");
        assertThat(cost.totalCost()).isEqualByComparingTo("6.75");
    }

    @Test
    @DisplayName("reasoning tokens are not charged twice")
    void doesNotDoubleChargeReasoning() {
        // 1M output tokens, 800k of which were reasoning. Reasoning is billed at
        // the output rate and is already inside outputTokens, so the cost must be
        // exactly the output rate for 1M — not 1.8M.
        TokenUsage usage = new TokenUsage(0, 1_000_000, 0, 0, 800_000);

        CostEstimate cost = calculator.calculate("anthropic", "claude-sonnet-5", usage);

        assertThat(cost.totalCost()).isEqualByComparingTo("15.00");
    }

    @Test
    @DisplayName("an unpriced model reports zero rather than failing the request")
    void unpricedModelReportsZero() {
        CostEstimate cost = calculator.calculate("openai", "some-unlisted-model", TokenUsage.of(1000, 1000));

        assertThat(cost.totalCost()).isEqualByComparingTo("0");
        assertThat(cost.provider()).isEqualTo("openai");
        assertThat(catalog.missCount()).isEqualTo(1);
        assertThat(catalog.unpricedModels()).contains("openai/some-unlisted-model");
    }

    @Test
    @DisplayName("cache reads default to the full input rate when no discount is catalogued")
    void defaultsCacheRatePessimistically() {
        catalog.put(new ModelPrice("openai", "no-cache-rate",
                new BigDecimal("2.00"), new BigDecimal("8.00"), null, null, "USD"));

        CostEstimate cost = calculator.calculate("openai", "no-cache-rate",
                TokenUsage.cached(1_000_000, 0, 1_000_000));

        // Over-reporting prompts someone to fix the catalog; under-reporting hides
        // spend until the invoice arrives.
        assertThat(cost.inputCost()).isEqualByComparingTo("2.00");
    }

    @Test
    @DisplayName("small token counts do not round away to zero")
    void retainsPrecisionOnSmallCounts() {
        CostEstimate cost = calculator.calculate("anthropic", "claude-sonnet-5", TokenUsage.of(1, 1));

        assertThat(cost.totalCost()).isGreaterThan(BigDecimal.ZERO);
    }
}
