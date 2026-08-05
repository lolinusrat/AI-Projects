package com.enterprise.ai.runtime.policy.budget;

import java.math.BigDecimal;
import reactor.core.publisher.Mono;

/**
 * Running totals of what has been spent against each budget counter.
 *
 * <p>A separate port because the right implementation depends entirely on the
 * deployment. A single instance can hold counters in memory. A fleet cannot:
 * ten instances each enforcing a tenth of the traffic against their own counter
 * will collectively allow ten times the cap, and nobody notices until the
 * invoice. That deployment needs {@code RedisBudgetLedger} or an equivalent
 * shared counter.
 */
public interface BudgetLedger {

    /**
     * Reads the current totals for a counter.
     *
     * @param key the counter key, scoped and period-stamped
     * @return the totals, or {@link Spend#ZERO} for a counter never written
     */
    Mono<Spend> current(String key);

    /**
     * Adds actual usage to a counter.
     *
     * @param key    the counter key
     * @param cost   money to add
     * @param tokens tokens to add
     */
    Mono<Void> add(String key, BigDecimal cost, long tokens);

    /**
     * What has been spent against one counter.
     *
     * @param cost   money spent
     * @param tokens tokens consumed
     */
    record Spend(BigDecimal cost, long tokens) {

        public static final Spend ZERO = new Spend(BigDecimal.ZERO, 0L);

        public Spend {
            cost = cost == null ? BigDecimal.ZERO : cost;
        }

        public Spend plus(BigDecimal additionalCost, long additionalTokens) {
            return new Spend(cost.add(additionalCost == null ? BigDecimal.ZERO : additionalCost),
                    tokens + additionalTokens);
        }
    }
}
