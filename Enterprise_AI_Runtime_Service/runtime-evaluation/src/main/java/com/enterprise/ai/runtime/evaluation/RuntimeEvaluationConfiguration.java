package com.enterprise.ai.runtime.evaluation;

import com.enterprise.ai.runtime.common.spi.EvaluationExecutor;
import com.enterprise.ai.runtime.common.spi.RuntimeEventPublisher;
import com.enterprise.ai.runtime.evaluation.check.CitationValidator;
import com.enterprise.ai.runtime.evaluation.check.GroundednessChecker;
import com.enterprise.ai.runtime.evaluation.check.SchemaValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires evaluation. */
@Configuration(proxyBeanMethods = false)
public class RuntimeEvaluationConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public SchemaValidator schemaValidator(ObjectMapper objectMapper) {
        return new SchemaValidator(objectMapper);
    }

    @Bean
    @ConditionalOnMissingBean
    public CitationValidator citationValidator() {
        return new CitationValidator();
    }

    @Bean
    @ConditionalOnMissingBean
    public GroundednessChecker groundednessChecker() {
        return new GroundednessChecker();
    }

    @Bean
    @ConditionalOnMissingBean
    public EvaluationExecutor evaluationExecutor(SchemaValidator schemaValidator,
                                                 CitationValidator citationValidator,
                                                 GroundednessChecker groundednessChecker,
                                                 RuntimeEventPublisher events) {
        return new DefaultEvaluationExecutor(schemaValidator, citationValidator,
                groundednessChecker, events);
    }
}
