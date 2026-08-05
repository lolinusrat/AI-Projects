package com.enterprise.ai.runtime.orchestration.stage;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.BudgetExceededException;
import com.enterprise.ai.runtime.common.spi.BudgetEnforcer;
import com.enterprise.ai.runtime.common.spi.RuntimeEventPublisher;
import com.enterprise.ai.runtime.orchestration.ExecutionStage;
import java.util.Map;
import reactor.core.publisher.Mono;

/** Refuses the request if it would breach a spend or token ceiling. */
public class BudgetStage implements ExecutionStage {

    private final BudgetEnforcer enforcer;
    private final RuntimeEventPublisher events;

    public BudgetStage(BudgetEnforcer enforcer, RuntimeEventPublisher events) {
        this.enforcer = enforcer;
        this.events = events;
    }

    @Override
    public String name() {
        return "budget";
    }

    @Override
    public int order() {
        return ORDER_BUDGET;
    }

    @Override
    public boolean appliesTo(ExecutionContext context) {
        // A cache hit spends nothing, so there is no ceiling for it to breach.
        // Refusing a free answer because a budget is exhausted would be actively
        // perverse: the cache is what the budget wanted.
        return !context.isShortCircuited() && !context.requirePolicies().budget().limits().isEmpty();
    }

    @Override
    public Mono<Void> execute(ExecutionContext context) {
        return enforcer.enforce(context)
                .onErrorResume(BudgetExceededException.class, refusal ->
                        publish(context, refusal).then(Mono.error(refusal)));
    }

    private Mono<Void> publish(ExecutionContext context, BudgetExceededException refusal) {
        return events.publish(new RuntimeEventPublisher.RuntimeEvent(
                RuntimeEventPublisher.RuntimeEvent.BUDGET_EXCEEDED,
                context.requestId(), context.tenant(), context.clock().instant(),
                Map.of(
                        "scope", refusal.scope(),
                        "application", context.application(),
                        "useCase", context.useCase(),
                        "details", refusal.details())));
    }
}
