package com.enterprise.ai.runtime.policy.budget;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.BudgetExceededException;
import com.enterprise.ai.runtime.common.model.Cost;
import com.enterprise.ai.runtime.common.model.TokenEstimator;
import com.enterprise.ai.runtime.common.model.TokenUsage;
import com.enterprise.ai.runtime.common.policy.BudgetPolicy;
import com.enterprise.ai.runtime.common.testing.RuntimeFixtures;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

class DefaultBudgetEnforcerTest {

    private InMemoryBudgetLedger ledger;
    private DefaultBudgetEnforcer enforcer;

    @BeforeEach
    void setUp() {
        ledger = new InMemoryBudgetLedger();
        enforcer = new DefaultBudgetEnforcer(ledger, new TokenEstimator());
    }

    private static BudgetPolicy tenantMonthlyCap(String limit) {
        return new BudgetPolicy(List.of(new BudgetPolicy.BudgetLimit(
                BudgetPolicy.BudgetScope.TENANT, BudgetPolicy.BudgetPeriod.MONTHLY,
                new BigDecimal(limit), null, "USD")), true);
    }

    private ExecutionContext contextWith(BudgetPolicy policy) {
        return RuntimeFixtures.preparedContext(RuntimeFixtures.invocation(),
                RuntimeFixtures.policiesWith(policy), false);
    }

    @Test
    @DisplayName("a request under the ceiling proceeds")
    void allowsWithinBudget() {
        StepVerifier.create(enforcer.enforce(contextWith(tenantMonthlyCap("100.00"))))
                .verifyComplete();
    }

    @Test
    @DisplayName("a counter already at its ceiling refuses, naming the scope that refused")
    void refusesAtCeiling() {
        ExecutionContext context = contextWith(tenantMonthlyCap("10.00"));

        // Spend it all, then try again.
        StepVerifier.create(enforcer.settle(context, new TokenUsage(1000, 500, 0),
                new Cost(new BigDecimal("6.00"), new BigDecimal("5.00"), "USD"))).verifyComplete();

        StepVerifier.create(enforcer.enforce(context))
                .verifyErrorSatisfies(failure -> {
                    assertThat(failure).isInstanceOf(BudgetExceededException.class);
                    BudgetExceededException refusal = (BudgetExceededException) failure;
                    // Specific enough that an on-call engineer can find the counter
                    // without guessing which of four nested caps fired.
                    assertThat(refusal.scope()).startsWith("tenant:acme:");
                    assertThat(refusal.details()).containsKeys("scope", "spent", "limit", "unit");
                    assertThat(refusal.retryable()).isFalse();
                });
    }

    @Test
    @DisplayName("a non-enforcing policy records what it would have blocked without blocking it")
    void observesWithoutEnforcing() {
        BudgetPolicy shadow = new BudgetPolicy(tenantMonthlyCap("1.00").limits(), false);
        ExecutionContext context = contextWith(shadow);

        StepVerifier.create(enforcer.settle(context, new TokenUsage(10, 10, 0),
                new Cost(new BigDecimal("5.00"), BigDecimal.ZERO, "USD"))).verifyComplete();

        // This is what lets a platform team publish a cap and watch it for a week
        // before it starts refusing anyone's traffic.
        StepVerifier.create(enforcer.enforce(context)).verifyComplete();
        assertThat(context.metadata()).containsKey("budget.would_block");
    }

    @Test
    @DisplayName("a per-request token ceiling is checked against the estimate, before anything is spent")
    void refusesOversizedRequest() {
        BudgetPolicy tinyRequestCap = new BudgetPolicy(List.of(new BudgetPolicy.BudgetLimit(
                BudgetPolicy.BudgetScope.REQUEST, BudgetPolicy.BudgetPeriod.REQUEST,
                null, 10L, "USD")), true);

        StepVerifier.create(enforcer.enforce(contextWith(tinyRequestCap)))
                .verifyErrorSatisfies(failure -> assertThat(failure)
                        .isInstanceOf(BudgetExceededException.class)
                        .hasMessageContaining("tokens"));
    }

    @Test
    @DisplayName("settlement accumulates, so the ledger tracks real spend rather than estimates")
    void settlesActualSpend() {
        ExecutionContext context = contextWith(tenantMonthlyCap("100.00"));

        StepVerifier.create(enforcer.settle(context, new TokenUsage(100, 50, 0),
                new Cost(new BigDecimal("1.50"), new BigDecimal("2.50"), "USD"))).verifyComplete();
        StepVerifier.create(enforcer.settle(context, new TokenUsage(100, 50, 0),
                new Cost(new BigDecimal("1.00"), new BigDecimal("1.00"), "USD"))).verifyComplete();

        String key = "tenant:acme:" + java.time.format.DateTimeFormatter.ofPattern("yyyy-MM")
                .withZone(java.time.ZoneOffset.UTC).format(context.clock().instant());

        StepVerifier.create(ledger.current(key))
                .assertNext(spend -> {
                    assertThat(spend.cost()).isEqualByComparingTo(new BigDecimal("6.00"));
                    assertThat(spend.tokens()).isEqualTo(300L);
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("a request-scoped limit never accumulates: it is a property of one call")
    void doesNotAccumulateRequestScope() {
        BudgetPolicy requestOnly = new BudgetPolicy(List.of(new BudgetPolicy.BudgetLimit(
                BudgetPolicy.BudgetScope.REQUEST, BudgetPolicy.BudgetPeriod.REQUEST,
                null, 1_000_000L, "USD")), true);
        ExecutionContext context = contextWith(requestOnly);

        StepVerifier.create(enforcer.settle(context, new TokenUsage(100, 100, 0),
                new Cost(new BigDecimal("1.00"), BigDecimal.ZERO, "USD"))).verifyComplete();

        StepVerifier.create(ledger.current("request:request:request"))
                .assertNext(spend -> assertThat(spend.tokens()).isZero())
                .verifyComplete();
    }

    @Test
    @DisplayName("no limits configured means no work at all")
    void skipsWhenUnlimited() {
        StepVerifier.create(enforcer.enforce(contextWith(BudgetPolicy.UNLIMITED))).verifyComplete();
    }
}
