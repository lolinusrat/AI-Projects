package com.enterprise.ai.guardrail.common.error;

import java.util.Map;

/**
 * The named guardrail profile is not in the published configuration.
 *
 * <p>Distinct from {@link PolicyResolutionException}, and the distinction decides
 * what an operator does at 3am. This one means the Control Plane answered and the
 * profile genuinely is not there — a typo in the Runtime Service's configuration,
 * or a profile that was never approved for publication. Retrying will not help.
 * The other means this service could not find out. Collapsing them into one error
 * makes a caller-side typo and a Control Plane outage indistinguishable in the
 * logs.
 */
public class PolicyNotFoundException extends GuardrailException {

    private static final long serialVersionUID = 1L;

    private final String profileId;

    public PolicyNotFoundException(String profileId) {
        super(GuardrailErrorCode.POLICY_NOT_FOUND,
                "no published guardrail profile named '" + profileId + "'",
                Map.of("profileId", String.valueOf(profileId)), null);
        this.profileId = profileId;
    }

    public String profileId() {
        return profileId;
    }
}
