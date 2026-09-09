package com.enterprise.ai.guardrail.orchestrator;

import com.enterprise.ai.guardrail.common.decision.Phase;
import com.enterprise.ai.guardrail.common.spi.GuardrailRule;
import com.enterprise.ai.guardrail.evidence.EvidenceCollector;
import com.enterprise.ai.guardrail.policy.GuardrailPolicyResolver;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Wires the pipelines.
 *
 * <p>Detectors are injected as a {@code List<GuardrailRule>}, which is how the
 * plug-in model actually works: Spring collects every bean of that type, wherever
 * it was declared, and neither pipeline holds a list of detector names that could
 * fall out of step with reality. Adding a detector — in this build, or in a jar
 * dropped on the classpath — is declaring a bean.
 */
@Configuration(proxyBeanMethods = false)
public class GuardrailOrchestratorConfiguration {

    private static final Logger log = LoggerFactory.getLogger(GuardrailOrchestratorConfiguration.class);

    @Bean
    @ConditionalOnMissingBean
    public RuleExecutor ruleExecutor() {
        return new RuleExecutor();
    }

    @Bean
    @ConditionalOnMissingBean
    public Redactor redactor() {
        return new Redactor();
    }

    @Bean
    @ConditionalOnMissingBean
    public DecisionAggregator decisionAggregator(Redactor redactor) {
        return new DecisionAggregator(redactor);
    }

    @Bean
    public GuardrailPipeline inputPipeline(
            List<GuardrailRule> rules, RuleExecutor executor,
            @Value("${guardrail.pipeline.short-circuit:true}") boolean shortCircuit) {
        GuardrailPipeline pipeline = new GuardrailPipeline(Phase.INPUT, rules, executor, shortCircuit);
        log.info("input pipeline registered {} detector(s): {}", pipeline.rules().size(),
                pipeline.rules().stream().map(GuardrailRule::id).toList());
        return pipeline;
    }

    @Bean
    public GuardrailPipeline outputPipeline(
            List<GuardrailRule> rules, RuleExecutor executor,
            @Value("${guardrail.pipeline.short-circuit:true}") boolean shortCircuit) {
        GuardrailPipeline pipeline = new GuardrailPipeline(Phase.OUTPUT, rules, executor, shortCircuit);
        log.info("output pipeline registered {} detector(s): {}", pipeline.rules().size(),
                pipeline.rules().stream().map(GuardrailRule::id).toList());
        return pipeline;
    }

    @Bean
    @ConditionalOnMissingBean
    public GuardrailOrchestrator guardrailOrchestrator(GuardrailPolicyResolver policyResolver,
                                                       GuardrailPipeline inputPipeline,
                                                       GuardrailPipeline outputPipeline,
                                                       DecisionAggregator aggregator,
                                                       EvidenceCollector evidenceCollector) {
        return new GuardrailOrchestrator(policyResolver, inputPipeline, outputPipeline,
                aggregator, evidenceCollector);
    }
}
