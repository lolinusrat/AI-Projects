package com.enterprise.ai.runtime.policy.budget;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import reactor.core.publisher.Mono;

/**
 * Process-local budget counters.
 *
 * <p><strong>Correct for exactly one instance.</strong> Run two and each
 * enforces the cap against its own share of the traffic, so the fleet allows the
 * cap multiplied by the instance count. That is not a subtle inefficiency; it is
 * the difference between a control and a suggestion, and it is why a production
 * deployment must configure a shared ledger.
 *
 * <p>Kept because it makes the service runnable and testable without Redis, and
 * because being explicit about the limitation is better than a shared ledger
 * quietly falling back to local counters when it cannot reach its backend.
 */
public class InMemoryBudgetLedger implements BudgetLedger {

    private final Map<String, Spend> counters = new ConcurrentHashMap<>();

    @Override
    public Mono<Spend> current(String key) {
        return Mono.fromSupplier(() -> counters.getOrDefault(key, Spend.ZERO));
    }

    @Override
    public Mono<Void> add(String key, BigDecimal cost, long tokens) {
        return Mono.fromRunnable(() ->
                // compute() rather than get-then-put: two settlements for the same
                // tenant landing concurrently would otherwise lose one of them, and
                // an under-counted ledger is exactly the bug a budget cannot have.
                counters.compute(key, (ignored, existing) ->
                        (existing == null ? Spend.ZERO : existing).plus(cost, tokens)));
    }

    /** Clears every counter. Test support; never called in production. */
    public void clear() {
        counters.clear();
    }
}
