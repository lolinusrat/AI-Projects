package com.enterprise.ai.runtime.policy.budget;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.BudgetExceededException;
import com.enterprise.ai.runtime.common.model.Cost;
import com.enterprise.ai.runtime.common.model.TokenEstimator;
import com.enterprise.ai.runtime.common.model.TokenUsage;
import com.enterprise.ai.runtime.common.policy.BudgetPolicy;
import com.enterprise.ai.runtime.common.spi.BudgetEnforcer;
import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Enforces spend and token ceilings before a request costs anything, and settles
 * the ledger once the real figures are known.
 *
 * <h2>What this can and cannot guarantee</h2>
 *
 * <p>A budget check before inference can only be approximate, and pretending
 * otherwise would be the more dangerous design. The runtime does not hold the
 * price catalog — the Model Gateway does, because it is the component that knows
 * which provider and model will serve the request. So this enforcer cannot price
 * a request before it runs.
 *
 * <p>What it does instead: refuse when the counter is <em>already</em> at or over
 * its ceiling, and refuse when the estimated tokens for this request would breach
 * a token ceiling. The consequence is bounded and worth stating plainly — a cap
 * can be overshot by at most the cost of the single request that crossed it.
 * Closing that gap entirely would mean putting a price catalog in this service,
 * duplicating the gateway's and drifting from it, which trades a bounded
 * overshoot for an unbounded reconciliation problem.
 *
 * <p>Counters are period-stamped rather than reset on a schedule. A monthly cap
 * rolls over by addressing a different key on the first of the month, so there is
 * no reset job to fail silently at midnight and leave last month's spend
 * blocking this month's traffic.
 */
public class DefaultBudgetEnforcer implements BudgetEnforcer {

    private static final Logger log = LoggerFactory.getLogger(DefaultBudgetEnforcer.class);

    private static final DateTimeFormatter HOURLY = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH")
            .withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter DAILY = DateTimeFormatter.ofPattern("yyyy-MM-dd")
            .withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter MONTHLY = DateTimeFormatter.ofPattern("yyyy-MM")
            .withZone(ZoneOffset.UTC);

    private final BudgetLedger ledger;
    private final TokenEstimator tokenEstimator;

    public DefaultBudgetEnforcer(BudgetLedger ledger, TokenEstimator tokenEstimator) {
        this.ledger = ledger;
        this.tokenEstimator = tokenEstimator;
    }

    @Override
    public Mono<Void> enforce(ExecutionContext context) {
        BudgetPolicy policy = context.requirePolicies().budget();
        if (policy.limits().isEmpty()) {
            return Mono.empty();
        }

        long estimatedTokens = estimateTokens(context);

        return Flux.fromIterable(policy.limits())
                .concatMap(limit -> check(context, policy, limit, estimatedTokens))
                .then();
    }

    private Mono<Void> check(ExecutionContext context, BudgetPolicy policy,
                             BudgetPolicy.BudgetLimit limit, long estimatedTokens) {
        String key = counterKey(context, limit);

        // A per-request ceiling has no accumulated history to read; it is a
        // property of this call alone.
        if (limit.scope() == BudgetPolicy.BudgetScope.REQUEST) {
            if (limit.maxTokens() != null && estimatedTokens > limit.maxTokens()) {
                return refuse(context, policy, key, BigDecimal.valueOf(estimatedTokens),
                        BigDecimal.valueOf(limit.maxTokens()), "tokens");
            }
            return Mono.empty();
        }

        return ledger.current(key).flatMap(spend -> {
            if (limit.maxCost() != null && spend.cost().compareTo(limit.maxCost()) >= 0) {
                return refuse(context, policy, key, spend.cost(), limit.maxCost(), "cost");
            }
            if (limit.maxTokens() != null && spend.tokens() + estimatedTokens > limit.maxTokens()) {
                return refuse(context, policy, key,
                        BigDecimal.valueOf(spend.tokens() + estimatedTokens),
                        BigDecimal.valueOf(limit.maxTokens()), "tokens");
            }
            return Mono.empty();
        });
    }

    /**
     * Refuses, or merely records the refusal when the policy is not yet enforcing.
     *
     * <p>The non-enforcing mode is what lets a platform team publish a new cap and
     * watch what it would have blocked for a week before it blocks anything. A cap
     * rolled straight to enforcing is a cap that takes down a team's feature on a
     * Friday.
     */
    private Mono<Void> refuse(ExecutionContext context, BudgetPolicy policy, String key,
                              BigDecimal spent, BigDecimal limit, String unit) {
        if (!policy.enforced()) {
            log.info("budget {} would have refused request {} ({} of {} {}), but the policy is not enforcing",
                    key, context.requestId(), spent, limit, unit);
            context.putMetadata("budget.would_block", key);
            return Mono.empty();
        }
        return Mono.error(new BudgetExceededException(key, spent, limit, unit));
    }

    @Override
    public Mono<Void> settle(ExecutionContext context, TokenUsage usage, Cost cost) {
        BudgetPolicy policy = context.requirePolicies().budget();
        if (policy.limits().isEmpty()) {
            return Mono.empty();
        }

        List<BudgetPolicy.BudgetLimit> accumulating = policy.limits().stream()
                .filter(limit -> limit.scope() != BudgetPolicy.BudgetScope.REQUEST)
                .toList();

        return Flux.fromIterable(accumulating)
                .concatMap(limit -> ledger.add(counterKey(context, limit),
                        cost.totalCost(), usage.totalTokens()))
                .then()
                .onErrorResume(failure -> {
                    // The caller already has their answer. Failing the request now
                    // because a counter could not be incremented would turn an
                    // accounting problem into an availability one.
                    log.error("could not settle budget for request {}: {}",
                            context.requestId(), failure.toString());
                    return Mono.empty();
                });
    }

    private String counterKey(ExecutionContext context, BudgetPolicy.BudgetLimit limit) {
        return limit.counterKey(context.application(), context.tenant(), context.user(),
                periodStamp(context, limit.period()));
    }

    private String periodStamp(ExecutionContext context, BudgetPolicy.BudgetPeriod period) {
        return switch (period) {
            case REQUEST -> "request";
            case HOURLY -> HOURLY.format(context.clock().instant());
            case DAILY -> DAILY.format(context.clock().instant());
            case MONTHLY -> MONTHLY.format(context.clock().instant());
        };
    }

    /**
     * Estimates the tokens this request will consume.
     *
     * <p>Prompt tokens are estimated from the composed text; output tokens are
     * assumed to hit the profile's ceiling. Assuming the worst case is deliberate:
     * a budget check that assumed an average response would let a run of long
     * generations sail past a cap it was supposed to hold.
     */
    private long estimateTokens(ExecutionContext context) {
        int promptTokens = context.composedPrompt()
                .map(composed -> tokenEstimator.estimatePrompt(composed.system(), composed.messages()))
                .orElse(0);
        int maxOutput = context.requirePolicies().modelProfile()
                .effectiveMaxOutputTokens(context.invocation().maxOutputTokens());
        return (long) promptTokens + maxOutput;
    }
}
