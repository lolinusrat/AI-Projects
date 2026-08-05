package com.enterprise.gateway.token;

import com.enterprise.gateway.common.model.CostEstimate;
import com.enterprise.gateway.common.model.TokenUsage;
import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.Optional;

/**
 * Prices a token count. The only component in the platform that does.
 *
 * <p>Deliberately trivial arithmetic in one place, because the interesting part
 * is not the multiplication — it is the set of conventions the multiplication
 * assumes, and those conventions have to hold identically for every provider or
 * cross-provider cost comparison is meaningless:
 *
 * <ul>
 *   <li><strong>Reasoning tokens are not priced separately.</strong> Every
 *       vendor that produces them bills them at the output rate, and
 *       {@link TokenUsage} already counts them inside {@code outputTokens}.
 *       Adding a line for them here would double-charge every reasoning call.
 *   <li><strong>Cache reads are input tokens at a different rate</strong>, not a
 *       separate category. {@link TokenUsage#billableInputTokens()} is the
 *       non-cached remainder, and the two are priced and summed.
 *   <li><strong>Cache writes are additive.</strong> They are a real charge on top
 *       of the input tokens, not a substitute for them.
 * </ul>
 *
 * <p>Division happens once, at the end, at {@link CostEstimate#SCALE} — dividing
 * each term by a million first and then summing accumulates rounding error
 * across every request, which is visible at the volumes this aggregates to.
 */
public class CostCalculator {

    private static final MathContext MC = new MathContext(20, RoundingMode.HALF_UP);

    private final PriceCatalog catalog;

    public CostCalculator(PriceCatalog catalog) {
        this.catalog = Objects.requireNonNull(catalog, "catalog must not be null");
    }

    /**
     * Prices one invocation.
     *
     * @return the cost, or a zero-valued {@link CostEstimate#unpriced} when the
     *         model is not in the catalog
     */
    public CostEstimate calculate(String providerId, String model, TokenUsage usage) {
        Optional<ModelPrice> found = catalog.find(providerId, model);
        if (found.isEmpty()) {
            return CostEstimate.unpriced(providerId, model, "USD");
        }
        return calculate(found.get(), usage);
    }

    /** Prices one invocation against a known rate card. */
    public CostEstimate calculate(ModelPrice price, TokenUsage usage) {
        BigDecimal billableInput = BigDecimal.valueOf(usage.billableInputTokens());
        BigDecimal cachedInput = BigDecimal.valueOf(usage.cachedInputTokens());
        BigDecimal output = BigDecimal.valueOf(usage.outputTokens());
        BigDecimal cacheWrite = BigDecimal.valueOf(usage.cacheWriteTokens());

        BigDecimal inputCost = billableInput.multiply(price.inputPerMillion(), MC)
                .add(cachedInput.multiply(price.effectiveCachedInputPerMillion(), MC), MC)
                .divide(ModelPrice.MILLION, CostEstimate.SCALE, RoundingMode.HALF_UP);

        BigDecimal outputCost = output.multiply(price.outputPerMillion(), MC)
                .divide(ModelPrice.MILLION, CostEstimate.SCALE, RoundingMode.HALF_UP);

        BigDecimal cacheCost = cacheWrite.multiply(price.effectiveCacheWritePerMillion(), MC)
                .divide(ModelPrice.MILLION, CostEstimate.SCALE, RoundingMode.HALF_UP);

        return new CostEstimate(price.providerId(), price.model(),
                inputCost, outputCost, cacheCost, price.currency());
    }

    /**
     * Prices a hypothetical call, for comparing routes before one is chosen.
     *
     * <p>Used by cost-biased routing policies, which need to know what an
     * alternative <em>would</em> have cost — a number that does not exist
     * anywhere after the fact.
     */
    public Optional<BigDecimal> estimateFor(String providerId, String model,
                                            long inputTokens, long outputTokens) {
        return catalog.find(providerId, model)
                .map(price -> calculate(price, TokenUsage.of(inputTokens, outputTokens)).totalCost());
    }
}
