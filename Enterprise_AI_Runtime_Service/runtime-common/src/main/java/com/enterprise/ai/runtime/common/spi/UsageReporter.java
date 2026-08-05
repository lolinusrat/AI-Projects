package com.enterprise.ai.runtime.common.spi;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.model.ChatOutcome;
import reactor.core.publisher.Mono;

/**
 * Writes the usage ledger entry for a request.
 *
 * <p>This is the record chargeback settles against, so it must be written for
 * every request that reached the gateway — including failed ones, cached ones
 * and cancelled streams. A ledger that only records successes systematically
 * understates spend, and the gap is exactly the traffic worth investigating.
 */
public interface UsageReporter {

    /**
     * Records a completed request.
     *
     * <p>Must not fail the request: the caller already has their answer. Failures
     * here are logged and counted, never propagated.
     *
     * @param context the request in flight
     * @param outcome what was returned
     */
    Mono<Void> record(ExecutionContext context, ChatOutcome outcome);

    /**
     * Records a request that ended in failure.
     *
     * @param context   the request in flight
     * @param errorType the wire discriminator of the failure
     * @param failure   the exception, for diagnostic detail
     */
    Mono<Void> recordFailure(ExecutionContext context, String errorType, Throwable failure);
}
