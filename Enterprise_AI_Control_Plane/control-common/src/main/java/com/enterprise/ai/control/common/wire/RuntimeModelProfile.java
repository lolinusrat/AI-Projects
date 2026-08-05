package com.enterprise.ai.control.common.wire;

import java.util.Set;

/**
 * A model profile, as the Runtime Service receives it.
 *
 * <p>Mirrors {@code com.enterprise.ai.runtime.common.policy.ModelProfile}.
 *
 * <p><strong>The candidate model list is not here, and must never be.</strong>
 * {@link com.enterprise.ai.control.common.spec.ModelProfileSpec} carries the
 * approved models a profile may resolve to; the projection into this record
 * drops them. Provider names, deployments and vendor model identifiers belong to
 * the Model Gateway alone, and the moment the execution plane can read them, an
 * application will eventually be able to ask for one — at which point the
 * profile indirection has been defeated and swapping a model is a coordinated
 * release again.
 *
 * @param name                      profile name callers reference
 * @param maxOutputTokens           hard ceiling on generation
 * @param contextWindowTokens       budget the context builder trims retrieval to fit
 * @param defaultTemperature        applied when the caller expresses no preference
 * @param maxTemperature            ceiling on a caller's preference
 * @param structuredOutputSupported whether a response schema may be enforced
 * @param streamingSupported        whether the streaming endpoint may execute this profile
 * @param allowedRegions            regions it may execute in; empty means unrestricted
 */
public record RuntimeModelProfile(
        String name,
        int maxOutputTokens,
        int contextWindowTokens,
        Double defaultTemperature,
        Double maxTemperature,
        boolean structuredOutputSupported,
        boolean streamingSupported,
        Set<String> allowedRegions) {

    public RuntimeModelProfile {
        allowedRegions = allowedRegions == null ? Set.of() : Set.copyOf(allowedRegions);
    }
}
