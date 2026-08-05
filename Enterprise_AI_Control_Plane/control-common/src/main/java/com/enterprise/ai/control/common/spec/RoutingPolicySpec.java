package com.enterprise.ai.control.common.spec;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.identity.ConfigurationRef;
import com.enterprise.ai.control.common.validation.ValidationResult;
import java.time.Duration;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * How a profile is executed, and where execution falls back to.
 *
 * <p>The split between this and the Model Gateway's routing is easy to get
 * wrong, so it is worth stating: choosing a <em>provider</em> for a profile is
 * the gateway's decision, because it holds the credentials and knows which
 * vendors are healthy. Choosing to give up on {@code enterprise-chat} and re-run
 * the request against {@code cheap-batch} is a judgement about the business
 * value of the call, and it is governed here.
 *
 * <p>Consequently the fields divide in two. Timeouts, attempts and the fallback
 * profile are published to the Runtime Service, which enforces them. Strategy,
 * weights and sovereignty are the gateway's provider-selection inputs and are
 * distributed on its own channel; they are governed here so that a sovereignty
 * rule is approved and audited like everything else, rather than living in a
 * gateway config file.
 *
 * @param modelProfile     the profile this policy governs
 * @param fallbackProfile  profile to retry against when the primary fails outright
 * @param requestTimeout   ceiling on a single attempt
 * @param maxAttempts      total attempts against the primary, including the first
 * @param streamingAllowed whether this policy may execute on the streaming endpoint
 * @param strategy         how the gateway picks among the profile's candidate models
 * @param weights          candidate model to weight, for {@link Strategy#WEIGHTED}
 * @param preferredRegions ordered region preference, for regional affinity
 * @param sovereignRegions regions traffic must never leave; empty means unconstrained
 */
public record RoutingPolicySpec(
        String modelProfile,
        String fallbackProfile,
        Duration requestTimeout,
        int maxAttempts,
        boolean streamingAllowed,
        Strategy strategy,
        Map<String, Integer> weights,
        List<String> preferredRegions,
        Set<String> sovereignRegions) implements ConfigurationSpec {

    public RoutingPolicySpec {
        requestTimeout = requestTimeout == null ? Duration.ofSeconds(60) : requestTimeout;
        strategy = strategy == null ? Strategy.PRIORITY : strategy;
        weights = weights == null ? Map.of() : Map.copyOf(weights);
        preferredRegions = preferredRegions == null ? List.of() : List.copyOf(preferredRegions);
        sovereignRegions = sovereignRegions == null ? Set.of() : Set.copyOf(sovereignRegions);
    }

    @Override
    public ConfigurationKind kind() {
        return ConfigurationKind.ROUTING_POLICY;
    }

    @Override
    public Set<ConfigurationRef> references() {
        Set<ConfigurationRef> refs = new LinkedHashSet<>();
        ApplicationSpec.addIfPresent(refs, ConfigurationKind.MODEL_PROFILE, modelProfile);
        ApplicationSpec.addIfPresent(refs, ConfigurationKind.MODEL_PROFILE, fallbackProfile);
        return refs;
    }

    public boolean hasFallback() {
        return fallbackProfile != null && !fallbackProfile.isBlank();
    }

    @Override
    public void validate(ValidationResult result) {
        result.addIf(ApplicationSpec.isBlank(modelProfile), "spec.modelProfile",
                        "a routing policy must name the profile it governs")
                .addIf(maxAttempts < 1, "spec.maxAttempts", "maxAttempts must be at least 1")
                .addIf(maxAttempts > 5, "spec.maxAttempts",
                        "maxAttempts above 5 turns a provider outage into a retry storm")
                .addIf(requestTimeout.isNegative() || requestTimeout.isZero(), "spec.requestTimeout",
                        "requestTimeout must be positive")
                // The direct cycle. A profile that falls back to itself retries the
                // failure it was escaping, doubling the latency of an outage before
                // reporting the same error.
                .addIf(hasFallback() && fallbackProfile.equals(modelProfile), "spec.fallbackProfile",
                        "a profile cannot fall back to itself")
                .addIf(strategy == Strategy.WEIGHTED && weights.isEmpty(), "spec.weights",
                        "a WEIGHTED strategy needs weights")
                .addIf(strategy == Strategy.WEIGHTED
                                && weights.values().stream().anyMatch(weight -> weight == null || weight < 0),
                        "spec.weights", "weights must be non-negative")
                .addIf(strategy == Strategy.WEIGHTED
                                && weights.values().stream().filter(Objects::nonNull)
                                .mapToInt(Integer::intValue).sum() == 0,
                        "spec.weights", "weights must not all be zero; no candidate could be selected")
                .addIf(strategy == Strategy.REGIONAL_AFFINITY && preferredRegions.isEmpty(),
                        "spec.preferredRegions",
                        "a REGIONAL_AFFINITY strategy needs at least one preferred region")
                .addIf(strategy == Strategy.SOVEREIGN && sovereignRegions.isEmpty(),
                        "spec.sovereignRegions",
                        "a SOVEREIGN strategy needs the regions traffic must stay within")
                // Sovereignty is a legal constraint; a fallback is an availability
                // one. Falling back out of a sovereign boundary during an outage is
                // exactly when the breach happens and exactly when nobody is looking.
                .addIf(!sovereignRegions.isEmpty() && hasFallback(), "spec.fallbackProfile",
                        "a sovereign policy must not declare a cross-profile fallback;"
                                + " availability failover would breach the residency constraint");
    }

    /** How the gateway picks among a profile's candidate models. */
    public enum Strategy {

        /** First healthy candidate, in the order the profile lists them. */
        PRIORITY,

        /** Split by declared weights, for staged rollout of a new model. */
        WEIGHTED,

        /** Whichever candidate is currently answering fastest. */
        LOWEST_LATENCY,

        /** Cheapest candidate that meets the profile's declared capabilities. */
        LOWEST_COST,

        /** Prefer candidates deployed near the caller, falling back outward. */
        REGIONAL_AFFINITY,

        /** Confine execution to named regions, refusing rather than leaving them. */
        SOVEREIGN
    }
}
