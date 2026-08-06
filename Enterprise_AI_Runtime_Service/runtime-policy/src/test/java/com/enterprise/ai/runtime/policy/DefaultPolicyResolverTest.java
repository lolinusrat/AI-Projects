package com.enterprise.ai.runtime.policy;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.ConfigurationException;
import com.enterprise.ai.runtime.common.exception.PolicyViolationException;
import com.enterprise.ai.runtime.common.model.ChatInvocation;
import com.enterprise.ai.runtime.common.policy.ApprovalPolicy;
import com.enterprise.ai.runtime.common.policy.BudgetPolicy;
import com.enterprise.ai.runtime.common.policy.EvaluationPolicy;
import com.enterprise.ai.runtime.common.policy.GuardrailPolicy;
import com.enterprise.ai.runtime.common.policy.ModelProfile;
import com.enterprise.ai.runtime.common.policy.RoutingPolicy;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import com.enterprise.ai.runtime.common.prompt.PromptDefinition;
import com.enterprise.ai.runtime.common.spi.ConfigurationSnapshot;
import com.enterprise.ai.runtime.common.spi.RuntimeConfigurationCache;
import com.enterprise.ai.runtime.common.testing.RuntimeFixtures;
import java.time.Duration;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

class DefaultPolicyResolverTest {

    /** A cache holding a fixed set of profiles and one optional routing policy. */
    private static RuntimeConfigurationCache cacheWith(Map<String, ModelProfile> profiles,
                                                       RoutingPolicy routing, boolean populated) {
        return new RuntimeConfigurationCache() {
            // This fake holds one fixed configuration, so pinning is the identity.
            @Override
            public ConfigurationSnapshot pin() {
                return this;
            }

            @Override
            public boolean isPopulated() {
                return populated;
            }

            @Override
            public String version() {
                return "config-7";
            }

            @Override
            public Optional<PromptDefinition> prompt(String promptId, String version, String environment) {
                return Optional.empty();
            }

            @Override
            public Optional<ModelProfile> modelProfile(String name, String environment) {
                return Optional.ofNullable(profiles.get(name));
            }

            @Override
            public Optional<RoutingPolicy> routingPolicy(PolicySelector selector) {
                return Optional.ofNullable(routing);
            }

            @Override
            public Optional<BudgetPolicy> budgetPolicy(PolicySelector selector) {
                return Optional.empty();
            }

            @Override
            public Optional<GuardrailPolicy> guardrailPolicy(PolicySelector selector) {
                return Optional.empty();
            }

            @Override
            public Optional<EvaluationPolicy> evaluationPolicy(PolicySelector selector) {
                return Optional.empty();
            }

            @Override
            public Optional<ApprovalPolicy> approvalPolicy(PolicySelector selector) {
                return Optional.empty();
            }

            @Override
            public Optional<RuntimePolicies.CachePolicy> cachePolicy(PolicySelector selector) {
                return Optional.empty();
            }
        };
    }

    private static final ModelProfile ENTERPRISE =
            new ModelProfile("enterprise-chat", 4096, 200_000, 0.2d, 1.0d, true, true, Set.of());
    private static final ModelProfile SOVEREIGN =
            new ModelProfile("sovereign-only", 2048, 128_000, null, null, false, true,
                    Set.of("australia"));
    private static final ModelProfile BATCH =
            new ModelProfile("cheap-batch", 1024, 128_000, 0.0d, 0.5d, true, false, Set.of());

    private static ExecutionContext contextFor(ChatInvocation invocation, boolean streaming,
                                               PromptDefinition prompt) {
        ExecutionContext context =
                new ExecutionContext(RuntimeFixtures.caller(), invocation, streaming);
        if (prompt != null) {
            context.prompt(prompt);
        }
        return context;
    }

    @Test
    @DisplayName("policies resolve as one set, stamped with the configuration version that governed")
    void resolvesTheWholeSetAtOnce() {
        var resolver = new DefaultPolicyResolver(
                cacheWith(Map.of("enterprise-chat", ENTERPRISE), null, true), "enterprise-chat");

        StepVerifier.create(resolver.resolve(
                        contextFor(RuntimeFixtures.invocation(), false, RuntimeFixtures.prompt())))
                .assertNext(policies -> {
                    assertThat(policies.modelProfile().name()).isEqualTo("enterprise-chat");
                    // One answer to "which configuration version ran".
                    assertThat(policies.version()).isEqualTo("config-7");
                    assertThat(policies.budget()).isEqualTo(BudgetPolicy.UNLIMITED);
                    assertThat(policies.guardrail()).isEqualTo(GuardrailPolicy.DISABLED);
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("the caller's profile wins, then the prompt's, then the platform default")
    void followsProfilePrecedence() {
        var resolver = new DefaultPolicyResolver(cacheWith(
                Map.of("enterprise-chat", ENTERPRISE, "cheap-batch", BATCH), null, true),
                "some-other-default");

        // Caller names one explicitly.
        StepVerifier.create(resolver.resolve(contextFor(ChatInvocation.builder()
                                .promptId("p").modelProfile("cheap-batch").build(),
                        false, RuntimeFixtures.prompt())))
                .assertNext(policies -> assertThat(policies.modelProfile().name())
                        .isEqualTo("cheap-batch"))
                .verifyComplete();

        // Caller names none: the prompt's approved profile applies.
        StepVerifier.create(resolver.resolve(contextFor(
                        ChatInvocation.builder().promptId("p").build(),
                        false, RuntimeFixtures.prompt())))
                .assertNext(policies -> assertThat(policies.modelProfile().name())
                        .isEqualTo("enterprise-chat"))
                .verifyComplete();
    }

    @Test
    @DisplayName("with no caller or prompt preference the platform default applies")
    void fallsBackToTheDefaultProfile() {
        var resolver = new DefaultPolicyResolver(
                cacheWith(Map.of("enterprise-chat", ENTERPRISE), null, true), "enterprise-chat");

        StepVerifier.create(resolver.resolve(contextFor(
                        ChatInvocation.builder().promptText("ad hoc").build(), false, null)))
                .assertNext(policies -> assertThat(policies.modelProfile().name())
                        .isEqualTo("enterprise-chat"))
                .verifyComplete();
    }

    @Test
    void refusesAnUnpublishedProfile() {
        var resolver = new DefaultPolicyResolver(
                cacheWith(Map.of("enterprise-chat", ENTERPRISE), null, true), "enterprise-chat");

        StepVerifier.create(resolver.resolve(contextFor(ChatInvocation.builder()
                        .promptId("p").modelProfile("no-such-profile").build(), false, null)))
                .verifyErrorSatisfies(failure -> assertThat(failure)
                        .isInstanceOf(PolicyViolationException.class)
                        .hasMessageContaining("no-such-profile"));
    }

    @Test
    @DisplayName("data residency is checked here, before the prompt leaves the service")
    void enforcesDataResidency() {
        // Checking at the gateway would already have put the payload in a region
        // that may not be allowed to hold it.
        var resolver = new DefaultPolicyResolver(
                cacheWith(Map.of("sovereign-only", SOVEREIGN), null, true), "sovereign-only");

        ExecutionContext outsideRegion = new ExecutionContext(
                new com.enterprise.ai.runtime.common.model.CallerIdentity("t", "r", "app", "uc",
                        "test", "us-east", null, "acme", null, Map.of()),
                ChatInvocation.builder().promptId("p").modelProfile("sovereign-only").build(),
                false);

        StepVerifier.create(resolver.resolve(outsideRegion))
                .verifyErrorSatisfies(failure -> assertThat(failure)
                        .isInstanceOf(PolicyViolationException.class)
                        .hasMessageContaining("us-east"));
    }

    @Test
    @DisplayName("a profile that forbids streaming is refused on the streaming path")
    void refusesStreamingForANonStreamingProfile() {
        var resolver = new DefaultPolicyResolver(
                cacheWith(Map.of("cheap-batch", BATCH), null, true), "cheap-batch");

        StepVerifier.create(resolver.resolve(contextFor(ChatInvocation.builder()
                        .promptId("p").modelProfile("cheap-batch").build(), true, null)))
                .verifyErrorSatisfies(failure -> assertThat(failure)
                        .isInstanceOf(PolicyViolationException.class)
                        .hasMessageContaining("streaming"));
    }

    @Test
    @DisplayName("a routing policy that forbids streaming refuses it too, even on a capable profile")
    void honoursRoutingStreamingFlag() {
        RoutingPolicy noStreaming =
                new RoutingPolicy("enterprise-chat", null, Duration.ofSeconds(30), 2, false);
        var resolver = new DefaultPolicyResolver(
                cacheWith(Map.of("enterprise-chat", ENTERPRISE), noStreaming, true),
                "enterprise-chat");

        StepVerifier.create(resolver.resolve(contextFor(
                        ChatInvocation.builder().promptId("p").build(), true, null)))
                .verifyError(PolicyViolationException.class);
    }

    @Test
    @DisplayName("an unpopulated cache is a retryable configuration error, not a policy violation")
    void refusesBeforeConfigurationArrives() {
        var resolver = new DefaultPolicyResolver(
                cacheWith(Map.of("enterprise-chat", ENTERPRISE), null, false), "enterprise-chat");

        StepVerifier.create(resolver.resolve(contextFor(RuntimeFixtures.invocation(), false, null)))
                .verifyErrorSatisfies(failure -> {
                    assertThat(failure).isInstanceOf(ConfigurationException.class);
                    assertThat(((ConfigurationException) failure).retryable()).isTrue();
                });
    }

    @Test
    void usesADefaultRoutingPolicyWhenNoneIsPublished() {
        var resolver = new DefaultPolicyResolver(
                cacheWith(Map.of("enterprise-chat", ENTERPRISE), null, true), "enterprise-chat");

        StepVerifier.create(resolver.resolve(contextFor(
                        ChatInvocation.builder().promptId("p").build(), false, null)))
                .assertNext(policies -> {
                    assertThat(policies.routing().modelProfile()).isEqualTo("enterprise-chat");
                    assertThat(policies.routing().maxAttempts()).isEqualTo(2);
                })
                .verifyComplete();
    }
}
