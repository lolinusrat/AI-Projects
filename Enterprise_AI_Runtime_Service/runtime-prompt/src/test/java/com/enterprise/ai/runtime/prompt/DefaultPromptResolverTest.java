package com.enterprise.ai.runtime.prompt;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.ConfigurationException;
import com.enterprise.ai.runtime.common.exception.InvalidRequestException;
import com.enterprise.ai.runtime.common.exception.PromptNotFoundException;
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
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

class DefaultPromptResolverTest {

    /** A cache holding one approved prompt, or nothing at all. */
    private static RuntimeConfigurationCache cacheWith(PromptDefinition prompt, boolean populated) {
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
                return "v1";
            }

            @Override
            public Optional<PromptDefinition> prompt(String promptId, String version,
                                                     String environment) {
                if (prompt == null || !prompt.promptId().equals(promptId)) {
                    return Optional.empty();
                }
                return version == null || version.equals(prompt.version())
                        ? Optional.of(prompt) : Optional.empty();
            }

            @Override
            public Optional<ModelProfile> modelProfile(String name, String environment) {
                return Optional.empty();
            }

            @Override
            public Optional<RoutingPolicy> routingPolicy(PolicySelector selector) {
                return Optional.empty();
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

    private static ExecutionContext contextFor(ChatInvocation invocation) {
        return new ExecutionContext(RuntimeFixtures.caller(), invocation, false);
    }

    @Test
    void resolvesApprovedPrompt() {
        var resolver = new DefaultPromptResolver(cacheWith(RuntimeFixtures.prompt(), true));

        StepVerifier.create(resolver.resolve(contextFor(RuntimeFixtures.invocation())))
                .assertNext(prompt -> {
                    assertThat(prompt.version()).isEqualTo("v3.1");
                    assertThat(prompt.isInline()).isFalse();
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("literal prompt text is stamped 'inline', keeping ungoverned traffic identifiable")
    void marksLiteralPromptsInline() {
        var resolver = new DefaultPromptResolver(cacheWith(null, true));
        ChatInvocation adHoc = ChatInvocation.builder().promptText("Summarise this.").build();

        StepVerifier.create(resolver.resolve(contextFor(adHoc)))
                .assertNext(prompt -> {
                    assertThat(prompt.isInline()).isTrue();
                    assertThat(prompt.version()).isEqualTo(PromptDefinition.INLINE_VERSION);
                    assertThat(prompt.userTemplate()).isEqualTo("Summarise this.");
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("an empty cache says 'come back shortly', not 'fix your code'")
    void distinguishesUnpopulatedCacheFromMissingPrompt() {
        // Telling an integrating team the wrong one costs them an afternoon.
        var resolver = new DefaultPromptResolver(cacheWith(RuntimeFixtures.prompt(), false));

        StepVerifier.create(resolver.resolve(contextFor(RuntimeFixtures.invocation())))
                .verifyErrorSatisfies(failure -> {
                    assertThat(failure).isInstanceOf(ConfigurationException.class);
                    assertThat(((ConfigurationException) failure).retryable()).isTrue();
                });
    }

    @Test
    void reportsUnknownPromptId() {
        var resolver = new DefaultPromptResolver(cacheWith(RuntimeFixtures.prompt(), true));
        ChatInvocation unknown = ChatInvocation.builder().promptId("no-such-prompt").build();

        StepVerifier.create(resolver.resolve(contextFor(unknown)))
                .verifyErrorSatisfies(failure -> {
                    assertThat(failure).isInstanceOf(PromptNotFoundException.class);
                    assertThat(((PromptNotFoundException) failure).details())
                            .containsEntry("reason", "unknown_prompt_id");
                });
    }

    @Test
    @DisplayName("an unknown version is distinguished from an unknown id")
    void reportsUnknownVersionSeparately() {
        // "No such prompt" and "that version was never approved" send an
        // integrator to completely different places.
        var resolver = new DefaultPromptResolver(cacheWith(RuntimeFixtures.prompt(), true));
        ChatInvocation pinned = ChatInvocation.builder()
                .promptId("customer-summary").promptVersion("v9.9").build();

        StepVerifier.create(resolver.resolve(contextFor(pinned)))
                .verifyErrorSatisfies(failure -> assertThat(
                        ((PromptNotFoundException) failure).details())
                        .containsEntry("reason", "unknown_version"));
    }

    @Test
    @DisplayName("a required variable the caller omitted is refused before anything is spent")
    void refusesMissingVariables() {
        PromptDefinition demanding = new PromptDefinition("customer-summary", "v3.1", null,
                "Summarise {{customerId}}.", Set.of("customerId"), Map.of(),
                "enterprise-chat", true, null);

        var resolver = new DefaultPromptResolver(cacheWith(demanding, true));
        ChatInvocation missing = ChatInvocation.builder().promptId("customer-summary").build();

        StepVerifier.create(resolver.resolve(contextFor(missing)))
                .verifyErrorSatisfies(failure -> assertThat(failure)
                        .isInstanceOf(InvalidRequestException.class)
                        .hasMessageContaining("customerId"));
    }

    @Test
    void refusesRequestWithNoInstruction() {
        var resolver = new DefaultPromptResolver(cacheWith(null, true));

        StepVerifier.create(resolver.resolve(contextFor(ChatInvocation.builder().build())))
                .verifyError(InvalidRequestException.class);
    }
}
