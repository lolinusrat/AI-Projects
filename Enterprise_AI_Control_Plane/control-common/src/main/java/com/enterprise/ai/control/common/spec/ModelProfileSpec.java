package com.enterprise.ai.control.common.spec;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.identity.ConfigurationRef;
import com.enterprise.ai.control.common.validation.ValidationResult;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * The logical execution envelope callers name instead of a vendor model.
 *
 * <p>The indirection that makes "switch the default model" a configuration
 * change rather than a coordinated release across every application. A caller
 * asks for {@code enterprise-chat}; which model that is today is decided here
 * and resolved by the gateway.
 *
 * <p><strong>{@link #candidateModels} never leaves this plane.</strong> It is
 * held so the profile can be validated against real model capabilities and so
 * governance can answer "what could this actually run on", and it is dropped
 * when the profile is projected into a runtime snapshot. The Runtime Service
 * receives limits and capabilities only — no provider, no model name, no
 * endpoint. That boundary is asserted by a test, because it is exactly the kind
 * of thing a later convenience change erodes.
 *
 * @param description               what the profile is for
 * @param candidateModels           approved models in priority order; control-plane only
 * @param maxOutputTokens           hard ceiling on generation
 * @param contextWindowTokens       budget the runtime trims retrieval to fit
 * @param defaultTemperature        applied when the caller expresses no preference
 * @param maxTemperature            ceiling on a caller's preference
 * @param structuredOutputSupported whether a response schema may be enforced
 * @param streamingSupported        whether this profile may be streamed
 * @param allowedRegions            regions it may execute in; empty means unrestricted
 */
public record ModelProfileSpec(
        String description,
        List<String> candidateModels,
        int maxOutputTokens,
        int contextWindowTokens,
        Double defaultTemperature,
        Double maxTemperature,
        boolean structuredOutputSupported,
        boolean streamingSupported,
        Set<String> allowedRegions) implements ConfigurationSpec {

    public ModelProfileSpec {
        candidateModels = candidateModels == null ? List.of() : List.copyOf(candidateModels);
        allowedRegions = allowedRegions == null ? Set.of() : Set.copyOf(allowedRegions);
    }

    @Override
    public ConfigurationKind kind() {
        return ConfigurationKind.MODEL_PROFILE;
    }

    @Override
    public Set<ConfigurationRef> references() {
        Set<ConfigurationRef> refs = new LinkedHashSet<>();
        candidateModels.forEach(model ->
                ApplicationSpec.addIfPresent(refs, ConfigurationKind.MODEL, model));
        return refs;
    }

    /** Capabilities every candidate model must support for this profile to be honest. */
    public Set<ModelSpec.Capability> requiredCapabilities() {
        Set<ModelSpec.Capability> required = new LinkedHashSet<>();
        if (structuredOutputSupported) {
            required.add(ModelSpec.Capability.JSON_SCHEMA);
        }
        if (streamingSupported) {
            required.add(ModelSpec.Capability.STREAMING);
        }
        return required;
    }

    @Override
    public void validate(ValidationResult result) {
        result.addIf(maxOutputTokens <= 0, "spec.maxOutputTokens", "maxOutputTokens must be positive")
                .addIf(contextWindowTokens <= 0, "spec.contextWindowTokens",
                        "contextWindowTokens must be positive")
                .addIf(maxOutputTokens > contextWindowTokens, "spec.maxOutputTokens",
                        "maxOutputTokens (" + maxOutputTokens + ") exceeds the profile's context window ("
                                + contextWindowTokens + ")")
                .addIf(candidateModels.isEmpty(), "spec.candidateModels",
                        "a profile needs at least one candidate model to resolve to")
                .addIf(candidateModels.size() != Set.copyOf(candidateModels).size(),
                        "spec.candidateModels", "candidate models must not repeat")
                .addIf(outOfRange(defaultTemperature), "spec.defaultTemperature",
                        "defaultTemperature must be between 0.0 and 2.0")
                .addIf(outOfRange(maxTemperature), "spec.maxTemperature",
                        "maxTemperature must be between 0.0 and 2.0")
                .addIf(defaultTemperature != null && maxTemperature != null
                                && defaultTemperature > maxTemperature, "spec.defaultTemperature",
                        "defaultTemperature (" + defaultTemperature + ") exceeds maxTemperature ("
                                + maxTemperature + "), so every request would be clamped below the default");
    }

    private static boolean outOfRange(Double temperature) {
        return temperature != null && (temperature < 0.0d || temperature > 2.0d);
    }
}
