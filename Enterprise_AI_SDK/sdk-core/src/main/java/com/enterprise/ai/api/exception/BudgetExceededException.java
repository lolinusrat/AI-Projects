package com.enterprise.ai.api.exception;

import java.math.BigDecimal;

/**
 * The caller's spend cap for the current period has been reached.
 *
 * <p>Raised before the provider is contacted, so a runaway workload costs
 * nothing beyond the budget it was granted.
 */
public class BudgetExceededException extends EnterpriseAIException {

    private final String scope;
    private final BigDecimal spent;
    private final BigDecimal limit;

    public BudgetExceededException(String scope, BigDecimal spent, BigDecimal limit) {
        super("budget exceeded for scope '" + scope + "': spent " + spent + " of " + limit);
        this.scope = scope;
        this.spent = spent;
        this.limit = limit;
    }

    /** The budget key that was exhausted, e.g. {@code tenant:acme:2026-08}. */
    public String scope() {
        return scope;
    }

    public BigDecimal spent() {
        return spent;
    }

    public BigDecimal limit() {
        return limit;
    }
}
