package com.enterprise.ai.guardrail.common.error;

import java.time.Duration;
import java.util.Map;

/**
 * Evaluation exceeded its time budget.
 *
 * <p>The budget is a policy value, not a constant, because how long safety
 * checking may take is a business decision: an interactive chat assistant cannot
 * spend 900ms on guardrails, and a batch document classifier can spend ten
 * seconds. Hard-coding it here would force the strictest use case's latency onto
 * the one that needed the most thorough checking.
 *
 * <p>What a timeout <em>means</em> is likewise the profile's decision, and it is
 * not obviously "allow". A request that timed out has not been checked, and
 * fail-closed profiles treat it exactly as they treat a detector that crashed.
 */
public class GuardrailTimeoutException extends GuardrailException {

    private static final long serialVersionUID = 1L;

    private final Duration budget;

    public GuardrailTimeoutException(String scope, Duration budget) {
        super(GuardrailErrorCode.EXECUTION_TIMEOUT,
                scope + " exceeded its budget of " + budget.toMillis() + "ms",
                Map.of("scope", String.valueOf(scope), "budgetMillis", String.valueOf(budget.toMillis())),
                null);
        this.budget = budget;
    }

    public Duration budget() {
        return budget;
    }
}
