package com.enterprise.ai.runtime.common.spi;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.model.Cost;
import com.enterprise.ai.runtime.common.model.TokenUsage;
import reactor.core.publisher.Mono;

/**
 * Refuses requests that would breach a spend or volume ceiling, and settles the
 * ledger once the real cost is known.
 *
 * <p>Two methods because a budget check has two halves, and only implementing
 * the first is the common mistake. {@link #enforce} runs before inference on an
 * estimate; {@link #settle} runs after, with the figure the gateway actually
 * reported. Without settlement the counters drift away from real spend and every
 * cap becomes advisory.
 */
public interface BudgetEnforcer {

    /**
     * Checks every applicable ceiling before the request is allowed to cost money.
     *
     * @param context a request whose policies have been resolved
     * @return completes empty when the request may proceed
     * @throws com.enterprise.ai.runtime.common.exception.BudgetExceededException
     *         signalled through the {@code Mono} when a ceiling refuses it
     */
    Mono<Void> enforce(ExecutionContext context);

    /**
     * Charges actual usage against the ledger after inference.
     *
     * <p>Must not fail the request. The answer has already been produced and, in
     * the streaming case, already delivered; refusing to return it because a
     * counter could not be incremented would turn an accounting problem into an
     * availability one. Failures here are logged and surfaced as a metric.
     *
     * @param context the request in flight
     * @param usage   tokens the gateway reported
     * @param cost    money the gateway reported
     */
    Mono<Void> settle(ExecutionContext context, TokenUsage usage, Cost cost);
}
