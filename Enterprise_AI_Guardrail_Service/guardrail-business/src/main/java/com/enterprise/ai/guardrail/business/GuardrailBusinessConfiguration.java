package com.enterprise.ai.guardrail.business;

import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers the business rule engine. */
@Configuration(proxyBeanMethods = false)
public class GuardrailBusinessConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public ConditionEvaluator conditionEvaluator() {
        return new ConditionEvaluator();
    }

    @Bean
    public BusinessRuleEngine businessRuleEngine(ConditionEvaluator evaluator) {
        return new BusinessRuleEngine(evaluator);
    }
}
