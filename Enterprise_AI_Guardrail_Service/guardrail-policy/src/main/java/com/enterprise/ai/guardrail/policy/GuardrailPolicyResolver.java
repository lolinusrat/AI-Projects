package com.enterprise.ai.guardrail.policy;

import com.enterprise.ai.guardrail.common.policy.GuardrailProfile;
import reactor.core.publisher.Mono;

/**
 * Resolves the guardrail profile a request must be evaluated under.
 *
 * <h2>This service does not own policy, and this interface is where that is enforced</h2>
 *
 * <p>The Runtime Service names a profile. This resolver turns that name into a
 * compiled profile by reading <em>published runtime configuration</em> — the
 * approved, versioned output of the Control Plane's publication pipeline — and by
 * no other route.
 *
 * <p>Specifically, no implementation may query the Prompt Registry, the Guardrail
 * Registry, the Policy Registry or any other registry. Those hold drafts,
 * proposals, rejected versions and work in progress; reading them would mean this
 * service enforcing rules nobody approved, and would quietly make the approval
 * workflow optional. The publication boundary exists precisely so that
 * "what is authored" and "what is enforced" are different things with a review
 * step between them, and the only way to keep that true is for the executing
 * service to have no path to the authoring side at all.
 *
 * <p>The practical consequence is that a policy change is not live until it is
 * published, and this service will happily go on enforcing the last published
 * version through a total Control Plane outage. That is the intended behaviour of
 * a data plane whose control plane is unavailable.
 */
public interface GuardrailPolicyResolver {

    /**
     * The compiled profile for {@code profileId}.
     *
     * <p>Errors with {@link com.enterprise.ai.guardrail.common.error.PolicyNotFoundException}
     * when the profile is genuinely absent from published configuration, and with
     * {@link com.enterprise.ai.guardrail.common.error.PolicyResolutionException}
     * when it could not be determined either way.
     */
    Mono<GuardrailProfile> resolve(String profileId);

    /**
     * Discards cached state so the next resolution re-reads published configuration.
     *
     * <p>Called when the Control Plane signals a new snapshot. Without it, a
     * published policy takes effect only after the refresh interval expires, which
     * is an uncomfortable answer to "we have revoked that rule, when does it stop
     * being enforced?"
     */
    default void invalidate(String profileId) {
        // Implementations without a cache have nothing to do.
    }

    /** Discards every cached profile. */
    default void invalidateAll() {
        // Implementations without a cache have nothing to do.
    }
}
