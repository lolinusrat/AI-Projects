package com.enterprise.ai.runtime.common.model;

import java.math.BigDecimal;
import java.util.Objects;

/**
 * The money a call cost, split the way a price catalog quotes it.
 *
 * <p>{@link BigDecimal}, never {@code double}. These figures aggregate into
 * per-tenant chargeback across millions of calls, and binary floating-point
 * drift is not acceptable in a number a finance team will act on. They are also
 * rendered as strings on the wire for the same reason — JSON's number type is a
 * double, so serialising a decimal as a number loses the precision immediately
 * before it reaches the ledger.
 *
 * <p>Costing is the gateway's job, because the gateway owns the price catalog
 * and knows which provider and model actually served the request. The runtime
 * records what it is told.
 *
 * @param inputCost  cost attributed to prompt tokens
 * @param outputCost cost attributed to generated tokens
 * @param currency   ISO 4217 code
 */
public record Cost(BigDecimal inputCost, BigDecimal outputCost, String currency) {

    public static final Cost ZERO_USD = new Cost(BigDecimal.ZERO, BigDecimal.ZERO, "USD");

    public Cost {
        Objects.requireNonNull(inputCost, "inputCost");
        Objects.requireNonNull(outputCost, "outputCost");
        Objects.requireNonNull(currency, "currency");
        if (inputCost.signum() < 0 || outputCost.signum() < 0) {
            throw new IllegalArgumentException("cost cannot be negative");
        }
    }

    public BigDecimal totalCost() {
        return inputCost.add(outputCost);
    }

    /**
     * Sums two costs.
     *
     * @throws IllegalArgumentException if the currencies differ — silently adding
     *                                  USD to EUR would corrupt a chargeback total
     *                                  in a way nobody would notice for a quarter
     */
    public Cost plus(Cost other) {
        if (other == null) {
            return this;
        }
        if (this.equals(ZERO_USD)) {
            return other;
        }
        if (other.equals(ZERO_USD)) {
            return this;
        }
        if (!currency.equals(other.currency)) {
            throw new IllegalArgumentException(
                    "cannot add costs in different currencies: " + currency + " and " + other.currency);
        }
        return new Cost(inputCost.add(other.inputCost), outputCost.add(other.outputCost), currency);
    }
}
