package com.enterprise.ai.api;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Estimated spend for a single model invocation, in the catalog's currency.
 *
 * <p>Amounts are {@link BigDecimal} rather than {@code double} because these
 * values are aggregated into per-tenant budgets and chargeback reports where
 * binary floating point drift is not acceptable.
 *
 * @param inputCost  cost attributed to prompt tokens
 * @param outputCost cost attributed to generated tokens
 * @param currency   ISO-4217 currency code, e.g. {@code USD}
 */
public record CostEstimate(BigDecimal inputCost, BigDecimal outputCost, String currency) {

    /** Scale used for persisted and reported cost figures (fractions of a cent matter at volume). */
    public static final int SCALE = 8;

    public static final CostEstimate ZERO_USD =
            new CostEstimate(BigDecimal.ZERO.setScale(SCALE), BigDecimal.ZERO.setScale(SCALE), "USD");

    public CostEstimate {
        inputCost = inputCost.setScale(SCALE, RoundingMode.HALF_UP);
        outputCost = outputCost.setScale(SCALE, RoundingMode.HALF_UP);
    }

    public BigDecimal totalCost() {
        return inputCost.add(outputCost);
    }

    public static CostEstimate zero(String currency) {
        return new CostEstimate(BigDecimal.ZERO, BigDecimal.ZERO, currency);
    }
}
