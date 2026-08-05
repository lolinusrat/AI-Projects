package com.enterprise.ai.control.common.spec;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.validation.ValidationResult;
import java.math.BigDecimal;
import java.util.Set;

/**
 * A concrete vendor model the enterprise has approved for use.
 *
 * <p>The only registry whose contents never reach the Runtime Service. Provider
 * names, deployment identifiers and vendor model strings are the Model Gateway's
 * to hold, and this record exists so that a {@link ModelProfileSpec} can be
 * validated against what the underlying models can actually do — not so the
 * execution plane can learn what it is talking to.
 *
 * <p>Concretely: a profile declaring {@code structuredOutputSupported} over a
 * model that cannot enforce a schema is a request that will fail in production,
 * against a vendor, on a caller's behalf. The Control Plane can refuse it at
 * submission because this registry knows the truth. Nobody else in the platform
 * does.
 *
 * @param name                human-readable name, e.g. {@code Claude Sonnet 5}
 * @param provider            vendor, e.g. {@code anthropic}
 * @param deployment          gateway deployment identifier the profile resolves through
 * @param vendorModelId       the exact string the provider expects
 * @param contextWindowTokens total context the model accepts
 * @param maxOutputTokens     most it will generate in one response
 * @param capabilities        what it can do
 * @param pricing             what it costs
 * @param availability        where it may legally and practically be called
 * @param status              where it is in the vendor's lifecycle
 */
public record ModelSpec(
        String name,
        String provider,
        String deployment,
        String vendorModelId,
        int contextWindowTokens,
        int maxOutputTokens,
        Set<Capability> capabilities,
        Pricing pricing,
        Set<String> availability,
        ModelStatus status) implements ConfigurationSpec {

    public ModelSpec {
        capabilities = capabilities == null ? Set.of() : Set.copyOf(capabilities);
        availability = availability == null ? Set.of() : Set.copyOf(availability);
        status = status == null ? ModelStatus.PREVIEW : status;
    }

    @Override
    public ConfigurationKind kind() {
        return ConfigurationKind.MODEL;
    }

    public boolean supports(Capability capability) {
        return capabilities.contains(capability);
    }

    /** Whether new profiles may still be pointed at this model. */
    public boolean isSelectable() {
        return status == ModelStatus.GENERAL_AVAILABILITY || status == ModelStatus.PREVIEW;
    }

    @Override
    public void validate(ValidationResult result) {
        result.addIf(ApplicationSpec.isBlank(name), "spec.name", "a model needs a name")
                .addIf(ApplicationSpec.isBlank(provider), "spec.provider", "a model needs a provider")
                .addIf(ApplicationSpec.isBlank(vendorModelId), "spec.vendorModelId",
                        "a model needs the identifier the provider expects")
                .addIf(contextWindowTokens <= 0, "spec.contextWindowTokens",
                        "contextWindowTokens must be positive")
                .addIf(maxOutputTokens <= 0, "spec.maxOutputTokens", "maxOutputTokens must be positive")
                .addIf(maxOutputTokens > contextWindowTokens, "spec.maxOutputTokens",
                        "maxOutputTokens (" + maxOutputTokens + ") exceeds the context window ("
                                + contextWindowTokens + ")")
                .addIf(availability.isEmpty(), "spec.availability",
                        "a model needs at least one region it may be called in");
        if (pricing == null) {
            result.add("spec.pricing", "a model needs pricing; without it no budget can be enforced");
        } else {
            pricing.validate(result);
        }
    }

    /**
     * What a model can do.
     *
     * <p>An enumeration rather than a set of booleans so a new capability is one
     * constant, and so a profile can ask "is this supported" generically instead
     * of through a growing chain of field comparisons.
     */
    public enum Capability {

        /** Accepts tool definitions and emits tool calls. */
        TOOL_CALLING,

        /** Can be constrained to a JSON schema during decoding. */
        JSON_SCHEMA,

        /** Supports incremental token streaming. */
        STREAMING,

        /** Accepts image input. */
        VISION,

        /** Accepts audio input. */
        AUDIO,

        /** Supports provider-side prompt caching. */
        PROMPT_CACHING,

        /** Emits explicit reasoning content. */
        EXTENDED_THINKING
    }

    /**
     * Unit prices, per million tokens, in {@code currency}.
     *
     * <p>Held here and not in the gateway's catalog because a budget policy is
     * approved against what a call is expected to cost, and the approver needs
     * the number in front of them. The gateway prices the actual call; this is
     * what governance was told.
     *
     * @param inputPerMillionTokens       prompt tokens
     * @param outputPerMillionTokens      generated tokens
     * @param cachedInputPerMillionTokens prompt tokens served from the provider's cache
     * @param currency                    ISO 4217 code
     */
    public record Pricing(
            BigDecimal inputPerMillionTokens,
            BigDecimal outputPerMillionTokens,
            BigDecimal cachedInputPerMillionTokens,
            String currency) {

        public Pricing {
            currency = currency == null || currency.isBlank() ? "USD" : currency;
        }

        void validate(ValidationResult result) {
            result.addIf(inputPerMillionTokens == null || inputPerMillionTokens.signum() < 0,
                            "spec.pricing.inputPerMillionTokens", "input price must be present and non-negative")
                    .addIf(outputPerMillionTokens == null || outputPerMillionTokens.signum() < 0,
                            "spec.pricing.outputPerMillionTokens", "output price must be present and non-negative")
                    .addIf(cachedInputPerMillionTokens != null && cachedInputPerMillionTokens.signum() < 0,
                            "spec.pricing.cachedInputPerMillionTokens", "cached input price must be non-negative")
                    .addIf(currency.length() != 3, "spec.pricing.currency",
                            "currency must be a three-letter ISO 4217 code");
        }
    }

    /** Where a model sits in its vendor's lifecycle. */
    public enum ModelStatus {

        /** Announced, usable, not yet guaranteed stable. */
        PREVIEW,

        /** Generally available and supported. */
        GENERAL_AVAILABILITY,

        /** Still serving, but no new profiles should point at it. */
        DEPRECATED,

        /** No longer served by the vendor. Any profile still naming it is broken. */
        RETIRED
    }
}
