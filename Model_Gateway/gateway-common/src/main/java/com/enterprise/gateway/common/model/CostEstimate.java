package com.enterprise.gateway.common.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;

/**
 * Priced spend for a single provider invocation, in the price catalog's currency.
 *
 * <p>Amounts are {@link BigDecimal} rather than {@code double} because they are
 * aggregated into per-tenant budgets and chargeback reports, where binary
 * floating-point drift is not acceptable. At a scale of {@value #SCALE} a
 * single token's cost is still represented exactly.
 *
 * @param provider     the provider that was billed
 * @param model        the provider-native model name that was billed
 * @param inputCost    cost attributed to prompt tokens, cache reads included at their discounted rate
 * @param outputCost   cost attributed to generated tokens
 * @param cacheCost    cost of writing to a prompt cache, zero where the provider does not charge for it
 * @param currency     ISO-4217 currency code, e.g. {@code USD}
 */
public record CostEstimate(
        String provider,
        String model,
        BigDecimal inputCost,
        BigDecimal outputCost,
        BigDecimal cacheCost,
        String currency) {

    /** Scale used for persisted and reported cost figures — fractions of a cent matter at volume. */
    public static final int SCALE = 10;

    public CostEstimate {
        Objects.requireNonNull(currency, "currency must not be null");
        inputCost = scale(inputCost);
        outputCost = scale(outputCost);
        cacheCost = scale(cacheCost);
    }

    private static BigDecimal scale(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(SCALE, RoundingMode.HALF_UP);
    }

    /**
     * A zero-cost estimate, used when the catalog has no price for the model.
     *
     * <p>Reported rather than thrown: an unpriced model is an operational gap to
     * fix in the catalog, not a reason to fail a request that already succeeded.
     * {@code enterprise.gateway.cost.unpriced} counts these so the gap is visible.
     */
    public static CostEstimate unpriced(String provider, String model, String currency) {
        return new CostEstimate(provider, model, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, currency);
    }

    public BigDecimal totalCost() {
        return inputCost.add(outputCost).add(cacheCost);
    }
}
