package com.enterprise.ai.control.common.spec;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.validation.ValidationResult;
import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Spend and volume ceilings, evaluated before a request is allowed to cost money.
 *
 * <p>Limits are a list rather than a fixed set of fields because they nest: a
 * per-request cap, a per-application daily cap and a per-tenant monthly cap all
 * apply to the same call, and the first one exceeded refuses it.
 *
 * <p>{@link #enforced} is what makes a new ceiling deployable. A platform team
 * can publish a limit with enforcement off, watch what it <em>would</em> have
 * blocked for a week, and turn it on once the number is one they can defend.
 * Rolling out a cap straight to enforcing is how a finance policy becomes an
 * outage.
 *
 * @param description what this budget is for
 * @param limits      ceilings to evaluate, in the order they should be reported
 * @param enforced    when false, limits are recorded but never refuse a request
 * @param alertAt     fraction of a limit at which to raise an alert, 0.0–1.0
 */
public record BudgetPolicySpec(
        String description,
        List<Limit> limits,
        boolean enforced,
        Double alertAt) implements ConfigurationSpec {

    public BudgetPolicySpec {
        limits = limits == null ? List.of() : List.copyOf(limits);
    }

    @Override
    public ConfigurationKind kind() {
        return ConfigurationKind.BUDGET_POLICY;
    }

    @Override
    public void validate(ValidationResult result) {
        result.addIf(limits.isEmpty(), "spec.limits", "a budget policy needs at least one limit")
                .addIf(alertAt != null && (alertAt <= 0.0d || alertAt > 1.0d), "spec.alertAt",
                        "alertAt must be a fraction between 0.0 (exclusive) and 1.0");

        Set<String> seen = new HashSet<>();
        for (int index = 0; index < limits.size(); index++) {
            Limit limit = limits.get(index);
            limit.validate(result, "spec.limits[" + index + "]");
            // Two ceilings on the same scope and period are not additive — the
            // tighter one silently wins and the looser one is dead configuration
            // that an approver believed they were setting.
            if (limit.scope() != null && limit.period() != null
                    && !seen.add(limit.scope() + "/" + limit.period())) {
                result.add("spec.limits[" + index + "]",
                        "a second " + limit.scope() + "/" + limit.period()
                                + " limit; the tighter one would silently win");
            }
        }
    }

    /**
     * One ceiling at one scope.
     *
     * @param scope     what the ceiling is charged against
     * @param period    the window it resets over
     * @param maxCost   spend ceiling in {@code currency}; null means no spend ceiling
     * @param maxTokens token ceiling; null means no token ceiling
     * @param currency  ISO 4217 code for {@code maxCost}
     */
    public record Limit(
            Scope scope,
            Period period,
            BigDecimal maxCost,
            Long maxTokens,
            String currency) {

        public Limit {
            currency = currency == null || currency.isBlank() ? "USD" : currency;
        }

        void validate(ValidationResult result, String path) {
            result.addIf(scope == null, path + ".scope", "a limit needs a scope")
                    .addIf(period == null, path + ".period", "a limit needs a period")
                    .addIf(maxCost == null && maxTokens == null, path,
                            "a limit must set a cost ceiling, a token ceiling, or both")
                    .addIf(maxCost != null && maxCost.signum() <= 0, path + ".maxCost",
                            "maxCost must be positive")
                    .addIf(maxTokens != null && maxTokens <= 0, path + ".maxTokens",
                            "maxTokens must be positive")
                    .addIf(currency.length() != 3, path + ".currency",
                            "currency must be a three-letter ISO 4217 code")
                    // A per-request ceiling that resets monthly is a ceiling on the
                    // first request of the month. The author meant Period.REQUEST.
                    .addIf(scope == Scope.REQUEST && period != null && period != Period.REQUEST,
                            path + ".period",
                            "a REQUEST-scoped limit must use period REQUEST; "
                                    + period + " would accumulate across calls");
        }

        /** Whether this limit is more restrictive than another at the same scope and period. */
        public boolean isTighterThan(Limit other) {
            Objects.requireNonNull(other, "other");
            if (maxCost != null && other.maxCost != null) {
                return maxCost.compareTo(other.maxCost) < 0;
            }
            if (maxTokens != null && other.maxTokens != null) {
                return maxTokens < other.maxTokens;
            }
            return false;
        }
    }

    /** What a ceiling is charged against. Mirrors the runtime's budget scopes. */
    public enum Scope {

        /** The single call in flight. */
        REQUEST,

        /** Everything one application spends. */
        APPLICATION,

        /** Everything one tenant spends; what chargeback settles against. */
        TENANT,

        /** Everything one end user spends. */
        USER
    }

    /** The window a ceiling resets over. */
    public enum Period {
        REQUEST, HOURLY, DAILY, MONTHLY
    }
}
