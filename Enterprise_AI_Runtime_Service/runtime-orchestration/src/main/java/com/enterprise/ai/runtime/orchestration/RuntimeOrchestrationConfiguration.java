package com.enterprise.ai.runtime.orchestration;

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
import com.enterprise.ai.runtime.orchestration.stage.ApprovalStage;
import com.enterprise.ai.runtime.orchestration.stage.BudgetStage;
import com.enterprise.ai.runtime.orchestration.stage.ConfigurationPinStage;
import com.enterprise.ai.runtime.orchestration.stage.InputGuardrailStage;
import com.enterprise.ai.runtime.orchestration.stage.PolicyResolutionStage;
import com.enterprise.ai.runtime.orchestration.stage.PromptCompositionStage;
import com.enterprise.ai.runtime.orchestration.stage.PromptResolutionStage;
import com.enterprise.ai.runtime.orchestration.stage.ResponseCacheLookupStage;
import com.enterprise.ai.runtime.orchestration.stage.RetrievalStage;
import java.time.Clock;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Assembles the pipeline.
 *
 * <p>Stages are declared as beans and collected into a {@link List}, so a
 * deployment can contribute an additional stage — a data-residency check, a
 * tenant-specific transform — without editing the pipeline. The pipeline sorts
 * by each stage's declared order, so contributing one is a matter of choosing a
 * number rather than of getting bean declaration order right.
 */
@Configuration(proxyBeanMethods = false)
public class RuntimeOrchestrationConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public Clock runtimeClock() {
        return Clock.systemUTC();
    }

    @Bean
    public ExecutionStage configurationPinStage(RuntimeConfigurationCache cache) {
        return new ConfigurationPinStage(cache);
    }

    @Bean
    public ExecutionStage promptResolutionStage(PromptResolver resolver) {
        return new PromptResolutionStage(resolver);
    }

    @Bean
    public ExecutionStage policyResolutionStage(PolicyResolver resolver) {
        return new PolicyResolutionStage(resolver);
    }

    @Bean
    public ExecutionStage retrievalStage(ContextBuilder contextBuilder) {
        return new RetrievalStage(contextBuilder);
    }

    @Bean
    public ExecutionStage promptCompositionStage(PromptComposer composer) {
        return new PromptCompositionStage(composer);
    }

    @Bean
    public ExecutionStage responseCacheLookupStage(ResponseCache cache) {
        return new ResponseCacheLookupStage(cache);
    }

    @Bean
    public ExecutionStage inputGuardrailStage(GuardrailExecutor guardrails,
                                              RuntimeEventPublisher events) {
        return new InputGuardrailStage(guardrails, events);
    }

    @Bean
    public ExecutionStage budgetStage(BudgetEnforcer enforcer, RuntimeEventPublisher events) {
        return new BudgetStage(enforcer, events);
    }

    @Bean
    public ExecutionStage approvalStage(ApprovalCoordinator coordinator, RuntimeEventPublisher events) {
        return new ApprovalStage(coordinator, events);
    }

    @Bean
    @ConditionalOnMissingBean
    public ExecutionPipeline executionPipeline(List<ExecutionStage> stages,
                                               ObjectProvider<StageObserver> observer) {
        return new ExecutionPipeline(stages, observer.getIfAvailable(() -> StageObserver.NO_OP));
    }

    @Bean
    @ConditionalOnMissingBean
    public PostInferenceProcessor postInferenceProcessor(GuardrailExecutor guardrails,
                                                         EvaluationExecutor evaluation,
                                                         ResponseCache cache,
                                                         BudgetEnforcer budget,
                                                         UsageReporter usage,
                                                         ObjectProvider<StageObserver> observer) {
        return new PostInferenceProcessor(guardrails, evaluation, cache, budget, usage,
                observer.getIfAvailable(() -> StageObserver.NO_OP));
    }

    @Bean
    @ConditionalOnMissingBean
    public RequestOrchestrator requestOrchestrator(ExecutionPipeline pipeline,
                                                   InferenceExecutor inference,
                                                   PostInferenceProcessor postInference,
                                                   ObjectProvider<StageObserver> observer,
                                                   Clock clock) {
        return new RequestOrchestrator(pipeline, inference, postInference,
                observer.getIfAvailable(() -> StageObserver.NO_OP), clock);
    }
}
