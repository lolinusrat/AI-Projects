package com.enterprise.ai.runtime.common.exception;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A spend or token ceiling was reached before the request was allowed to cost
 * anything.
 *
 * <p>Raised <em>before</em> inference, never after. Discovering that a call
 * exceeded the budget once the provider has already been paid makes the budget a
 * report rather than a control.
 */
public class BudgetExceededException extends RuntimeServiceException {

    private final String scope;

    /**
     * @param scope  the ledger key that refused, e.g. {@code tenant:acme:2026-08} —
     *               specific enough that an on-call engineer can look up the exact
     *               counter without guessing which of four nested caps fired
     * @param spent  what has been spent against that key
     * @param limit  the ceiling
     * @param unit   {@code cost} or {@code tokens}, so the two numbers are readable
     */
    public BudgetExceededException(String scope, BigDecimal spent, BigDecimal limit, String unit) {
        super(ErrorType.BUDGET_EXCEEDED,
                "budget exceeded for " + scope + ": " + spent + " of " + limit + " " + unit,
                details(scope, spent, limit, unit));
        this.scope = scope;
    }

    public String scope() {
        return scope;
    }

    private static Map<String, Object> details(String scope, BigDecimal spent, BigDecimal limit, String unit) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("scope", scope);
        // Strings, not JSON numbers: these figures reach a chargeback ledger and
        // JSON's number type is a double.
        details.put("spent", spent == null ? "0" : spent.toPlainString());
        details.put("limit", limit == null ? "0" : limit.toPlainString());
        details.put("unit", unit);
        return details;
    }
}
