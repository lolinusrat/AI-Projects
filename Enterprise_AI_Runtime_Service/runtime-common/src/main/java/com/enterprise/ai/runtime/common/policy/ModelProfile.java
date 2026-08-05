package com.enterprise.ai.runtime.common.policy;

import java.util.Objects;
import java.util.Set;

/**
 * The execution envelope a caller selected by name, e.g. {@code enterprise-chat}.
 *
 * <p>Note what is absent: no provider, no model name, no endpoint, no
 * credential. Those are the Model Gateway's to choose and hold. A profile
 * describes the <em>limits and capabilities</em> the runtime must respect while
 * executing, which is exactly the subset the runtime needs to enforce policy
 * without acquiring provider knowledge.
 *
 * <p>This is what makes "switch the default model" a control-plane configuration
 * change rather than a release of this service.
 *
 * @param name                      the profile name callers reference
 * @param maxOutputTokens           hard ceiling on generation, overriding a larger caller request
 * @param contextWindowTokens       budget the context builder trims retrieval to fit
 * @param defaultTemperature        applied when the caller expresses no preference
 * @param maxTemperature            ceiling applied to a caller's preference
 * @param structuredOutputSupported whether a response schema can be enforced during decoding
 * @param streamingSupported        whether {@code /v1/chat/stream} may execute this profile
 * @param allowedRegions            regions this profile may execute in; empty means unrestricted
 */
public record ModelProfile(
        String name,
        int maxOutputTokens,
        int contextWindowTokens,
        Double defaultTemperature,
        Double maxTemperature,
        boolean structuredOutputSupported,
        boolean streamingSupported,
        Set<String> allowedRegions) {

    public ModelProfile {
        Objects.requireNonNull(name, "name");
        if (maxOutputTokens <= 0) {
            throw new IllegalArgumentException("maxOutputTokens must be positive for profile " + name);
        }
        if (contextWindowTokens <= 0) {
            throw new IllegalArgumentException("contextWindowTokens must be positive for profile " + name);
        }
        allowedRegions = allowedRegions == null ? Set.of() : Set.copyOf(allowedRegions);
    }

    /**
     * Clamps a caller's requested output ceiling to the profile's.
     *
     * @param requested caller's preference, may be null
     * @return the effective ceiling
     */
    public int effectiveMaxOutputTokens(Integer requested) {
        if (requested == null || requested <= 0) {
            return maxOutputTokens;
        }
        return Math.min(requested, maxOutputTokens);
    }

    /**
     * Clamps a caller's requested temperature to the profile's.
     *
     * @param requested caller's preference, may be null
     * @return the effective temperature, possibly null if the profile sets no default
     */
    public Double effectiveTemperature(Double requested) {
        if (requested == null) {
            return defaultTemperature;
        }
        if (maxTemperature == null) {
            return requested;
        }
        return Math.min(requested, maxTemperature);
    }

    /** Whether this profile is permitted to execute in the given region. */
    public boolean permitsRegion(String region) {
        return allowedRegions.isEmpty() || allowedRegions.contains(region);
    }
}
