package com.enterprise.ai.guardrail.observability;

import com.enterprise.ai.guardrail.evidence.EvidenceCollector;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.tracing.Tracer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires metrics and tracing. */
@Configuration(proxyBeanMethods = false)
public class GuardrailObservabilityConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public GuardrailMetrics guardrailMetrics(MeterRegistry registry,
                                             ObjectProvider<EvidenceCollector> collector) {
        GuardrailMetrics metrics = new GuardrailMetrics(registry);
        // Bound lazily through the provider: the evidence collector and the metrics
        // bean are in different modules with no dependency between them, and a hard
        // requirement here would make metrics unavailable in a deployment that has
        // legitimately disabled the audit store for a test.
        collector.ifAvailable(evidence ->
                metrics.bindEvidenceBuffer(evidence::bufferedCount, evidence::droppedCount));
        return metrics;
    }

    @Bean
    @ConditionalOnBean(Tracer.class)
    @ConditionalOnMissingBean
    public GuardrailTracing guardrailTracing(Tracer tracer) {
        return new GuardrailTracing(tracer);
    }
}
