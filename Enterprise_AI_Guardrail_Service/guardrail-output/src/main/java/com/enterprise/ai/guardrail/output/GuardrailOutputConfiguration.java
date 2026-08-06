package com.enterprise.ai.guardrail.output;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers the output detectors. */
@Configuration(proxyBeanMethods = false)
public class GuardrailOutputConfiguration {

    @Bean
    public SchemaValidationGuardrail schemaValidationGuardrail(ObjectMapper objectMapper) {
        return new SchemaValidationGuardrail(objectMapper);
    }

    @Bean
    public CitationValidationGuardrail citationValidationGuardrail() {
        return new CitationValidationGuardrail();
    }

    @Bean
    public GroundednessGuardrail groundednessGuardrail() {
        return new GroundednessGuardrail();
    }

    @Bean
    public ContentSafetyGuardrail contentSafetyGuardrail() {
        return new ContentSafetyGuardrail();
    }

    @Bean
    public ComplianceGuardrail complianceGuardrail() {
        return new ComplianceGuardrail();
    }
}
