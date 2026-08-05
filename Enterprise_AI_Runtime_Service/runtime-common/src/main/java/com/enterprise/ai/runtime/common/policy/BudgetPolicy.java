package com.enterprise.ai.runtime.common.policy;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;

/**
 * Spend and volume ceilings, evaluated before a request is allowed to cost money.
 *
 * <p>Limits are a list rather than a fixed set of fields because they nest: a
 * request cap, a per-application daily cap and a per-tenant monthly cap all
 * apply to the same call, and the first one exceeded is the one that refuses it.
 *
 * @param limits   the ceilings to evaluate, in the order they should be reported
 * @param enforced when false, limits are evaluated and recorded but never refuse a
 *                 request — the setting that lets a platform team roll out a new cap
 *                 and watch what it <em>would</em> have blocked before it blocks anything
 */
public record BudgetPolicy(List<BudgetLimit> limits, boolean enforced) {

    public static final BudgetPolicy UNLIMITED = new BudgetPolicy(List.of(), false);

    public BudgetPolicy {
        limits = limits == null ? List.of() : List.copyOf(limits);
    }

    /**
     * One ceiling at one scope.
     *
     * @param scope     what the ceiling applies to
     * @param period    the window it resets over
     * @param maxCost   spend ceiling in {@code currency}; null means no spend ceiling
     * @param maxTokens token ceiling; null means no token ceiling
     * @param currency  ISO 4217 code for {@code maxCost}
     */
    public record BudgetLimit(
            BudgetScope scope,
            BudgetPeriod period,
            BigDecimal maxCost,
            Long maxTokens,
            String currency) {

        public BudgetLimit {
            Objects.requireNonNull(scope, "scope");
            Objects.requireNonNull(period, "period");
            currency = currency == null ? "USD" : currency;
            if (maxCost == null && maxTokens == null) {
                throw new IllegalArgumentException(
                        "a budget limit at scope " + scope + " sets neither a cost nor a token ceiling");
            }
        }

        /**
         * The ledger key this limit accumulates against.
         *
         * <p>The period is part of the key, so a monthly cap rolls over simply by
         * addressing a different counter rather than by a scheduled reset job that
         * can fail silently at midnight on the first of the month.
         */
        public String counterKey(String application, String tenant, String user, String periodStamp) {
            String subject = switch (scope) {
                case REQUEST -> "request";
                case APPLICATION -> application;
                case TENANT -> tenant;
                case USER -> user == null ? "anonymous" : user;
            };
            return scope.name().toLowerCase(java.util.Locale.ROOT) + ":" + subject + ":" + periodStamp;
        }
    }

    /** What a ceiling is charged against. */
    public enum BudgetScope {

        /** The single call in flight; refuses a request that would be too expensive on its own. */
        REQUEST,

        /** Everything one application spends. */
        APPLICATION,

        /** Everything one tenant spends, which is what chargeback settles against. */
        TENANT,

        /** Everything one end user spends. */
        USER
    }

    /** The window a ceiling resets over. */
    public enum BudgetPeriod {
        REQUEST, HOURLY, DAILY, MONTHLY
    }
}
