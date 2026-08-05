package com.enterprise.ai.guardrail.common.error;

import java.util.Map;

/**
 * The published policy could not be resolved.
 *
 * <p>The Control Plane is unreachable, returned something unparseable, or the
 * cache holds nothing usable for the profile. A 503: this service cannot say what
 * the policy is, so it cannot enforce it, and it must not guess.
 *
 * <p>Note what does <em>not</em> reach here. A Control Plane outage on its own is
 * survivable, because the resolver serves the last known good snapshot from cache
 * for as long as the profile's staleness ceiling allows — the Control Plane is a
 * management plane, and this service continuing to enforce yesterday's approved
 * policy through a management-plane outage is correct behaviour. This exception
 * means that fallback was exhausted too.
 *
 * @see PolicyNotFoundException
 */
public class PolicyResolutionException extends GuardrailException {

    private static final long serialVersionUID = 1L;

    public PolicyResolutionException(String profileId, String reason, Throwable cause) {
        super(GuardrailErrorCode.POLICY_RESOLUTION_FAILED,
                "could not resolve guardrail policy '" + profileId + "': " + reason,
                Map.of("profileId", String.valueOf(profileId), "reason", String.valueOf(reason)),
                cause);
    }
}
