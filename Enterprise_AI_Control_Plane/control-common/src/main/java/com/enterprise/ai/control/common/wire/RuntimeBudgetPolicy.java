package com.enterprise.ai.control.common.wire;

import java.math.BigDecimal;
import java.util.List;

/**
 * Budgets, as the Runtime Service receives it.
 *
 * <p>Mirrors {@code com.enterprise.ai.runtime.common.policy.BudgetPolicy}.
 *
 * @param limits   ceilings to evaluate, in the order they should be reported
 * @param enforced when false, limits are recorded but never refuse a request
 */
public record RuntimeBudgetPolicy(List<BudgetLimit> limits, boolean enforced) {

    public RuntimeBudgetPolicy {
        limits = limits == null ? List.of() : List.copyOf(limits);
    }

    /**
     * One ceiling at one scope.
     *
     * @param scope     what the ceiling is charged against
     * @param period    the window it resets over
     * @param maxCost   spend ceiling in {@code currency}
     * @param maxTokens token ceiling
     * @param currency  ISO 4217 code
     */
    public record BudgetLimit(
            BudgetScope scope,
            BudgetPeriod period,
            BigDecimal maxCost,
            Long maxTokens,
            String currency) {
    }

    /** What a ceiling is charged against. Constant names are wire values. */
    public enum BudgetScope {
        REQUEST,
        APPLICATION,
        TENANT,
        USER
    }

    /** The window a ceiling resets over. Constant names are wire values. */
    public enum BudgetPeriod {
        REQUEST,
        HOURLY,
        DAILY,
        MONTHLY
    }
}
