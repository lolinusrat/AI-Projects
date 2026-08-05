package com.enterprise.ai.runtime.cache.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprise.ai.runtime.common.policy.ApprovalPolicy;
import com.enterprise.ai.runtime.common.policy.BudgetPolicy;
import com.enterprise.ai.runtime.common.policy.EvaluationPolicy;
import com.enterprise.ai.runtime.common.policy.GuardrailPolicy;
import com.enterprise.ai.runtime.common.policy.ModelProfile;
import com.enterprise.ai.runtime.common.policy.RoutingPolicy;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import com.enterprise.ai.runtime.common.prompt.PromptDefinition;
import com.enterprise.ai.runtime.common.spi.RuntimeConfigurationCache.PolicySelector;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RuntimeConfigurationCacheTest {

    private static final PolicySelector SELECTOR = new PolicySelector(
            "retail-dashboard", "customer-summary", "production", "australia",
            "acme", "enterprise-chat", "customer-summary");

    private static RuntimeConfigurationSnapshot snapshot(List<RuntimeConfigurationSnapshot.PolicyBinding> bindings) {
        return new RuntimeConfigurationSnapshot("v1", "production", Instant.now(),
                Map.of("customer-summary", List.of(
                        new PromptDefinition("customer-summary", "v3.0", "old", null,
                                Set.of(), Map.of(), "enterprise-chat", true, null),
                        new PromptDefinition("customer-summary", "v3.1", "new", null,
                                Set.of(), Map.of(), "enterprise-chat", false, 8000))),
                Map.of("customer-summary", "v3.1"),
                Map.of("enterprise-chat", new ModelProfile("enterprise-chat", 4096, 200_000,
                        0.2d, 1.0d, true, true, Set.of())),
                bindings);
    }

    private static RuntimeConfigurationSnapshot.PolicyBinding binding(
            String application, String useCase, String profile,
            GuardrailPolicy guardrail, BudgetPolicy budget) {
        return new RuntimeConfigurationSnapshot.PolicyBinding(application, useCase, profile,
                null, budget, guardrail, null, null, null);
    }

    @Test
    @DisplayName("an unpopulated cache reports itself unready rather than answering wrongly")
    void startsUnpopulated() {
        InMemoryRuntimeConfigurationCache cache =
                new InMemoryRuntimeConfigurationCache("production");

        assertThat(cache.isPopulated()).isFalse();
        assertThat(cache.version()).isEqualTo("unpopulated");
        assertThat(cache.prompt("customer-summary", null, "production")).isEmpty();
    }

    @Test
    @DisplayName("publication swaps the whole snapshot at once")
    void publishesAtomically() {
        InMemoryRuntimeConfigurationCache cache =
                new InMemoryRuntimeConfigurationCache("production");
        cache.publish(snapshot(List.of()));

        assertThat(cache.isPopulated()).isTrue();
        assertThat(cache.version()).isEqualTo("v1");
        assertThat(cache.modelProfile("enterprise-chat", "production")).isPresent();
    }

    @Test
    @DisplayName("configuration for another environment is refused, not served")
    void refusesForeignEnvironment() {
        // Staging policy reaching a production instance presents as subtly wrong
        // behaviour — the kind an auditor finds rather than a monitor.
        InMemoryRuntimeConfigurationCache cache =
                new InMemoryRuntimeConfigurationCache("production");

        assertThatThrownBy(() -> cache.publish(RuntimeConfigurationSnapshot.empty("staging")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("staging")
                .hasMessageContaining("production");
    }

    @Test
    @DisplayName("no pinned version resolves to the current approved one")
    void resolvesCurrentVersion() {
        InMemoryRuntimeConfigurationCache cache =
                new InMemoryRuntimeConfigurationCache("production");
        cache.publish(snapshot(List.of()));

        assertThat(cache.prompt("customer-summary", null, "production"))
                .hasValueSatisfying(prompt -> assertThat(prompt.version()).isEqualTo("v3.1"));
    }

    @Test
    @DisplayName("a pinned version is served exactly, so a caller can hold a version steady")
    void resolvesPinnedVersion() {
        InMemoryRuntimeConfigurationCache cache =
                new InMemoryRuntimeConfigurationCache("production");
        cache.publish(snapshot(List.of()));

        assertThat(cache.prompt("customer-summary", "v3.0", "production"))
                .hasValueSatisfying(prompt -> assertThat(prompt.systemTemplate()).isEqualTo("old"));
        assertThat(cache.prompt("customer-summary", "v9.9", "production")).isEmpty();
    }

    @Test
    @DisplayName("a more specific binding overrides just the policy it names")
    void layersPoliciesBySpecificity() {
        // This is what lets one high-risk use case tighten its guardrails without
        // restating the budget it is happy with — and what stops a general default
        // silently ceasing to apply to whoever copied it a year ago.
        GuardrailPolicy platformDefault = new GuardrailPolicy(
                List.of(GuardrailPolicy.Check.PII), List.of(),
                GuardrailPolicy.FailureMode.ANNOTATE, Duration.ofSeconds(2), false);
        GuardrailPolicy strict = new GuardrailPolicy(
                List.of(GuardrailPolicy.Check.PROMPT_INJECTION, GuardrailPolicy.Check.PII),
                List.of(GuardrailPolicy.Check.CONTENT_SAFETY),
                GuardrailPolicy.FailureMode.BLOCK, Duration.ofSeconds(2), false);

        BudgetPolicy platformBudget = new BudgetPolicy(
                List.of(new BudgetPolicy.BudgetLimit(BudgetPolicy.BudgetScope.TENANT,
                        BudgetPolicy.BudgetPeriod.MONTHLY,
                        new java.math.BigDecimal("5000"), null, "USD")), true);

        InMemoryRuntimeConfigurationCache cache =
                new InMemoryRuntimeConfigurationCache("production");
        cache.publish(snapshot(List.of(
                binding(null, null, null, platformDefault, platformBudget),
                binding(null, "customer-summary", null, strict, null))));

        assertThat(cache.guardrailPolicy(SELECTOR)).hasValue(strict);
        // The budget was not restated by the specific binding, so it is inherited.
        assertThat(cache.budgetPolicy(SELECTOR)).hasValue(platformBudget);
    }

    @Test
    @DisplayName("a binding that does not match is not applied")
    void ignoresNonMatchingBindings() {
        GuardrailPolicy otherTeam = new GuardrailPolicy(List.of(GuardrailPolicy.Check.JAILBREAK),
                List.of(), GuardrailPolicy.FailureMode.BLOCK, Duration.ofSeconds(1), false);

        InMemoryRuntimeConfigurationCache cache =
                new InMemoryRuntimeConfigurationCache("production");
        cache.publish(snapshot(List.of(binding("some-other-app", null, null, otherTeam, null))));

        assertThat(cache.guardrailPolicy(SELECTOR)).isEmpty();
    }

    @Test
    @DisplayName("the most specific of several matching bindings wins")
    void prefersTheMostSpecificBinding() {
        GuardrailPolicy broad = new GuardrailPolicy(List.of(GuardrailPolicy.Check.PII), List.of(),
                GuardrailPolicy.FailureMode.ANNOTATE, Duration.ofSeconds(1), false);
        GuardrailPolicy narrow = new GuardrailPolicy(List.of(GuardrailPolicy.Check.JAILBREAK),
                List.of(), GuardrailPolicy.FailureMode.BLOCK, Duration.ofSeconds(1), false);

        InMemoryRuntimeConfigurationCache cache =
                new InMemoryRuntimeConfigurationCache("production");
        // Declared least-specific first, to prove ordering is by specificity and
        // not by declaration order.
        cache.publish(snapshot(List.of(
                binding(null, null, null, broad, null),
                binding("retail-dashboard", "customer-summary", "enterprise-chat", narrow, null))));

        assertThat(cache.guardrailPolicy(SELECTOR)).hasValue(narrow);
    }

    @Test
    @DisplayName("properties convert into a servable snapshot")
    void buildsSnapshotFromProperties() {
        RuntimeConfigurationProperties properties = new RuntimeConfigurationProperties(
                "local-1", "local",
                List.of(new RuntimeConfigurationProperties.PromptProperties(
                        "greeting", "v1", true, "Be brief.", "Greet {{name}}.",
                        Set.of("name"), Map.of(), "enterprise-chat", false, 4000)),
                List.of(new RuntimeConfigurationProperties.ProfileProperties(
                        "enterprise-chat", 2048, 100_000, 0.1d, 0.9d, true, true, Set.of())),
                List.of(new RuntimeConfigurationProperties.BindingProperties(
                        null, null, null,
                        new RuntimeConfigurationProperties.RoutingProperties(
                                "cheap-batch", Duration.ofSeconds(30), 3, true),
                        null, null, null, null,
                        new RuntimeConfigurationProperties.CacheProperties(
                                true, Duration.ofMinutes(2), false))));

        RuntimeConfigurationSnapshot built = properties.toSnapshot();

        assertThat(built.version()).isEqualTo("local-1");
        assertThat(built.prompt("greeting", null))
                .hasValueSatisfying(prompt -> {
                    assertThat(prompt.version()).isEqualTo("v1");
                    assertThat(prompt.allowCallerSystemPrompt()).isFalse();
                    assertThat(prompt.requiredVariables()).containsExactly("name");
                });
        assertThat(built.modelProfile("enterprise-chat"))
                .hasValueSatisfying(profile -> assertThat(profile.maxOutputTokens()).isEqualTo(2048));

        PolicySelector anySelector = new PolicySelector("app", "uc", "local", "au",
                "acme", "enterprise-chat", "greeting");
        assertThat(built.<RoutingPolicy>resolvePolicy(anySelector,
                RuntimeConfigurationSnapshot.PolicyBinding::routing))
                .hasValueSatisfying(routing -> assertThat(routing.fallbackProfile())
                        .isEqualTo("cheap-batch"));
        assertThat(built.<RuntimePolicies.CachePolicy>resolvePolicy(anySelector,
                RuntimeConfigurationSnapshot.PolicyBinding::cache))
                .hasValueSatisfying(cache -> assertThat(cache.enabled()).isTrue());
    }

    @Test
    @DisplayName("empty properties leave the cache unpopulated rather than serving nothing as something")
    void treatsEmptyPropertiesAsUnpopulated() {
        RuntimeConfigurationProperties empty =
                new RuntimeConfigurationProperties(null, null, null, null, null);

        assertThat(empty.isEmpty()).isTrue();
        assertThat(empty.environment()).isEqualTo("local");
    }

    @Test
    void convertsEveryPolicyType() {
        var binding = new RuntimeConfigurationProperties.BindingProperties(
                "app", "uc", "profile",
                new RuntimeConfigurationProperties.RoutingProperties(null, null, null, null),
                new RuntimeConfigurationProperties.BudgetProperties(true, List.of(
                        new RuntimeConfigurationProperties.LimitProperties(
                                BudgetPolicy.BudgetScope.APPLICATION, BudgetPolicy.BudgetPeriod.DAILY,
                                new java.math.BigDecimal("10"), null, "USD"))),
                new RuntimeConfigurationProperties.GuardrailProperties(
                        List.of(GuardrailPolicy.Check.PII), List.of(),
                        GuardrailPolicy.FailureMode.REDACT, Duration.ofSeconds(1), true),
                new RuntimeConfigurationProperties.EvaluationProperties(
                        List.of(EvaluationPolicy.Check.SCHEMA_VALIDATION), List.of(),
                        0.5d, 0.7d, true, Duration.ofSeconds(2)),
                new RuntimeConfigurationProperties.ApprovalProperties(
                        ApprovalPolicy.Mode.MANUAL, new java.math.BigDecimal("50"),
                        Duration.ofSeconds(45), Set.of("high-risk")),
                new RuntimeConfigurationProperties.CacheProperties(false, null, null));

        var converted = binding.toBinding();

        assertThat(converted.specificity()).isEqualTo(3);
        assertThat(converted.budget().enforced()).isTrue();
        assertThat(converted.guardrail().failureMode()).isEqualTo(GuardrailPolicy.FailureMode.REDACT);
        assertThat(converted.guardrail().allowsTrafficWhenUnavailable()).isTrue();
        assertThat(converted.evaluation().blockBelowMinimum()).isTrue();
        assertThat(converted.approval().mode()).isEqualTo(ApprovalPolicy.Mode.MANUAL);
        assertThat(converted.cache().enabled()).isFalse();
    }
}
