package com.enterprise.gateway.api.ledger;

import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.common.model.InferenceResponse;
import reactor.core.publisher.Mono;

/**
 * Writes one durable row per served request.
 *
 * <p>Separate from metrics, and not a duplicate of them. Metrics are aggregated,
 * bounded and lossy by design — they answer "what did we spend on this model
 * last week". The ledger is per-request and carries the identifiers metrics
 * deliberately exclude, because chargeback and audit need to answer "which
 * tenant, which application, which principal", and a time series cannot hold
 * that without its cardinality exploding.
 *
 * <p>Recording must never fail a request. The model has already answered and
 * the vendor has already charged for it; losing the answer because a bookkeeping
 * insert failed would turn a database blip into a user-visible outage.
 * Implementations therefore swallow their own errors.
 */
public interface UsageLedger {

    /** Records a served request. Errors are absorbed, never propagated. */
    Mono<Void> record(InferenceRequest request, InferenceResponse response);

    /**
     * A ledger that discards everything.
     *
     * <p>The default when no database is configured, so the gateway runs in
     * development and in tests without one. Logged at startup, because an
     * enterprise deployment silently keeping no usage record would be a
     * compliance problem discovered at the worst possible moment.
     */
    final class NoOp implements UsageLedger {

        @Override
        public Mono<Void> record(InferenceRequest request, InferenceResponse response) {
            return Mono.empty();
        }
    }
}
