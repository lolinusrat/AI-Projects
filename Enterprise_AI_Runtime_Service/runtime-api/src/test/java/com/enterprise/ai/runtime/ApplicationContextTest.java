package com.enterprise.ai.runtime;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.spi.ApprovalCoordinator;
import com.enterprise.ai.runtime.common.spi.BudgetEnforcer;
import com.enterprise.ai.runtime.common.spi.ContextBuilder;
import com.enterprise.ai.runtime.common.spi.EvaluationExecutor;
import com.enterprise.ai.runtime.common.spi.GuardrailExecutor;
import com.enterprise.ai.runtime.common.spi.InferenceExecutor;
import com.enterprise.ai.runtime.common.spi.PolicyResolver;
import com.enterprise.ai.runtime.common.spi.PromptComposer;
import com.enterprise.ai.runtime.common.spi.PromptResolver;
import com.enterprise.ai.runtime.common.spi.ResponseCache;
import com.enterprise.ai.runtime.common.spi.RuntimeConfigurationCache;
import com.enterprise.ai.runtime.common.spi.RuntimeEventPublisher;
import com.enterprise.ai.runtime.common.spi.StageObserver;
import com.enterprise.ai.runtime.common.spi.UsageReporter;
import com.enterprise.ai.runtime.orchestration.ExecutionPipeline;
import com.enterprise.ai.runtime.orchestration.ExecutionStage;
import com.enterprise.ai.runtime.orchestration.RequestOrchestrator;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Proves the whole service wires together.
 *
 * <p>Worth more than it looks. Every capability is a separate module contributing
 * beans to ports it does not know the other implementations of, and the failure
 * this catches — a missing bean, a duplicate implementation of a port, a
 * configuration class that is not scanned — produces a service that compiles
 * perfectly and cannot start. A unit test of every module individually would
 * still miss all of it.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
// Spring Boot disables metrics export in tests by default. This service exposes
// a Prometheus scrape endpoint as part of its API, so the registry has to exist
// here for the wiring assertion to mean anything.
@AutoConfigureObservability
class ApplicationContextTest {

    @Autowired
    private RequestOrchestrator orchestrator;

    @Autowired
    private ExecutionPipeline pipeline;

    @Autowired
    private RuntimeConfigurationCache configuration;

    @Test
    @DisplayName("every stage port resolves to exactly one implementation")
    void wiresEveryPort(@Autowired PromptResolver promptResolver,
                        @Autowired PromptComposer promptComposer,
                        @Autowired PolicyResolver policyResolver,
                        @Autowired ContextBuilder contextBuilder,
                        @Autowired GuardrailExecutor guardrails,
                        @Autowired BudgetEnforcer budget,
                        @Autowired ApprovalCoordinator approval,
                        @Autowired InferenceExecutor inference,
                        @Autowired EvaluationExecutor evaluation,
                        @Autowired UsageReporter usage,
                        @Autowired ResponseCache cache,
                        @Autowired RuntimeEventPublisher events,
                        @Autowired StageObserver observer) {
        assertThat(orchestrator).isNotNull();
        assertThat(List.of(promptResolver, promptComposer, policyResolver, contextBuilder,
                        guardrails, budget, approval, inference, evaluation, usage, cache,
                        events, observer))
                .doesNotContainNull();
    }

    @Test
    @DisplayName("the pipeline runs its stages in the documented order")
    void ordersStages() {
        // Pinned deliberately. The sequence is a correctness property — policy
        // cannot resolve before the prompt names a profile, the cache key does not
        // exist before composition — so a reordering must fail a test rather than
        // silently change what the service enforces.
        assertThat(pipeline.stages().stream().map(ExecutionStage::name).toList())
                .containsExactly(
                        "configuration_pin",
                        "prompt_resolution",
                        "policy_resolution",
                        "retrieval",
                        "composition",
                        "cache_lookup",
                        "input_guardrails",
                        "budget",
                        "approval");
    }

    @Test
    @DisplayName("the local configuration stand-in populates the runtime configuration cache")
    void loadsLocalConfiguration() {
        assertThat(configuration.isPopulated()).isTrue();
        assertThat(configuration.version()).isEqualTo("local-configuration");
        assertThat(configuration.modelProfile("enterprise-chat", "local")).isPresent();
        assertThat(configuration.prompt("customer-summary", null, "local"))
                .hasValueSatisfying(prompt -> assertThat(prompt.version()).isEqualTo("v3.1"));
    }
}
