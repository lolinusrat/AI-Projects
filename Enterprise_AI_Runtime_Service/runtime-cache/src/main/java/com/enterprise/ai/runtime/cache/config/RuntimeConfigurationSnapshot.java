package com.enterprise.ai.runtime.cache.config;

import com.enterprise.ai.runtime.common.policy.ApprovalPolicy;
import com.enterprise.ai.runtime.common.policy.BudgetPolicy;
import com.enterprise.ai.runtime.common.policy.EvaluationPolicy;
import com.enterprise.ai.runtime.common.policy.GuardrailPolicy;
import com.enterprise.ai.runtime.common.policy.ModelProfile;
import com.enterprise.ai.runtime.common.policy.RoutingPolicy;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import com.enterprise.ai.runtime.common.prompt.PromptDefinition;
import com.enterprise.ai.runtime.common.spi.RuntimeConfigurationCache.PolicySelector;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * One immutable publication of approved configuration from the control plane.
 *
 * <p>Deliberately whole-snapshot rather than incremental. A partial update can
 * apply a new budget alongside an old guardrail policy and leave the runtime in
 * a combination nobody approved and nobody can reproduce. Swapping one immutable
 * snapshot for another means every request sees a set of policies that was
 * approved together, and the version on the response says which one.
 *
 * <p>Scoped to a single {@code environment}. An instance of the Runtime Service
 * is deployed per environment, so holding several would only create the
 * opportunity to serve production traffic with staging policy.
 *
 * @param version         control-plane version identifier, echoed for audit
 * @param environment     the environment this snapshot is approved for
 * @param publishedAt     when the control plane produced it
 * @param prompts         approved prompt versions, by prompt id
 * @param currentVersions the version served when a caller pins none, by prompt id
 * @param modelProfiles   published profiles, by name
 * @param policyBindings  layered policy rules, applied most-specific first
 */
public record RuntimeConfigurationSnapshot(
        String version,
        String environment,
        Instant publishedAt,
        Map<String, List<PromptDefinition>> prompts,
        Map<String, String> currentVersions,
        Map<String, ModelProfile> modelProfiles,
        List<PolicyBinding> policyBindings) {

    public RuntimeConfigurationSnapshot {
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(environment, "environment");
        publishedAt = publishedAt == null ? Instant.now() : publishedAt;
        prompts = prompts == null ? Map.of() : Map.copyOf(prompts);
        currentVersions = currentVersions == null ? Map.of() : Map.copyOf(currentVersions);
        modelProfiles = modelProfiles == null ? Map.of() : Map.copyOf(modelProfiles);
        // Sorted once, at publication, so every request resolution walks the list
        // in precedence order without re-sorting on the hot path.
        policyBindings = policyBindings == null ? List.of()
                : policyBindings.stream()
                        .sorted(Comparator.comparingInt(PolicyBinding::specificity).reversed())
                        .toList();
    }

    /** The empty snapshot a freshly started instance holds before the control plane publishes. */
    public static RuntimeConfigurationSnapshot empty(String environment) {
        return new RuntimeConfigurationSnapshot("unpopulated", environment, Instant.EPOCH,
                Map.of(), Map.of(), Map.of(), List.of());
    }

    public boolean isPopulated() {
        return !"unpopulated".equals(version);
    }

    /**
     * Finds an approved prompt version.
     *
     * @param promptId the reference
     * @param version  a pinned version, or null for the current approved one
     */
    public Optional<PromptDefinition> prompt(String promptId, String version) {
        List<PromptDefinition> versions = prompts.get(promptId);
        if (versions == null || versions.isEmpty()) {
            return Optional.empty();
        }
        String wanted = version != null && !version.isBlank() ? version : currentVersions.get(promptId);
        if (wanted == null) {
            return Optional.empty();
        }
        return versions.stream().filter(definition -> wanted.equals(definition.version())).findFirst();
    }

    public Optional<ModelProfile> modelProfile(String name) {
        return name == null ? Optional.empty() : Optional.ofNullable(modelProfiles.get(name));
    }

    /**
     * Resolves one policy by walking bindings from most specific to least.
     *
     * <p>This is what gives policy inheritance: a platform-wide guardrail default
     * can be published once, and a single high-risk use case can override just
     * that policy without restating the budget, the routing and the evaluation
     * rules it is happy with. Restating them is how the general default silently
     * stops applying to the team that copied it a year ago.
     */
    public <T> Optional<T> resolvePolicy(PolicySelector selector, Function<PolicyBinding, T> extractor) {
        for (PolicyBinding binding : policyBindings) {
            if (binding.matches(selector)) {
                T policy = extractor.apply(binding);
                if (policy != null) {
                    return Optional.of(policy);
                }
            }
        }
        return Optional.empty();
    }

    /**
     * A policy rule and the scope it applies to.
     *
     * <p>A null selector field means "any". Each policy field is independently
     * nullable, so a binding may set only the one policy it means to override.
     *
     * @param application  application this binding applies to, or null for any
     * @param useCase      use case this binding applies to, or null for any
     * @param modelProfile profile this binding applies to, or null for any
     */
    public record PolicyBinding(
            String application,
            String useCase,
            String modelProfile,
            RoutingPolicy routing,
            BudgetPolicy budget,
            GuardrailPolicy guardrail,
            EvaluationPolicy evaluation,
            ApprovalPolicy approval,
            RuntimePolicies.CachePolicy cache) {

        /** How many selector fields this binding constrains; higher wins. */
        public int specificity() {
            int score = 0;
            if (application != null) {
                score++;
            }
            if (useCase != null) {
                score++;
            }
            if (modelProfile != null) {
                score++;
            }
            return score;
        }

        public boolean matches(PolicySelector selector) {
            return matches(application, selector.application())
                    && matches(useCase, selector.useCase())
                    && matches(modelProfile, selector.modelProfile());
        }

        private static boolean matches(String constraint, String actual) {
            return constraint == null || constraint.equals(actual);
        }
    }
}
