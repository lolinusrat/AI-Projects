package com.enterprise.ai.guardrail.policy;

import com.enterprise.ai.guardrail.policy.wire.PublishedGuardrailPolicy;
import reactor.core.publisher.Mono;

/**
 * Reads published runtime configuration from the Control Plane.
 *
 * <p>The only outbound dependency this service has, and deliberately a narrow
 * one: two read methods against the publication endpoint. There is no write path,
 * no registry path and no admin path, because this service has nothing to say to
 * the Control Plane — it consumes decisions somebody else approved.
 */
public interface ControlPlaneClient {

    /**
     * Fetches one published guardrail policy.
     *
     * <p>Completes empty when the Control Plane answers definitively that no such
     * published profile exists. That is distinct from erroring, which means the
     * question could not be answered — and the two lead to a 404 and a 503
     * respectively, which are very different pages for an operator to be woken by.
     */
    Mono<PublishedGuardrailPolicy> fetchPolicy(String profileId);

    /**
     * The identifier of the current published snapshot.
     *
     * <p>Polled cheaply so that the expensive fetch happens only when something
     * has actually changed. A snapshot identifier that has not moved means every
     * cached profile is still current, however old it is — freshness here is a
     * property of the publication, not of the clock.
     */
    Mono<String> currentSnapshotId();
}
