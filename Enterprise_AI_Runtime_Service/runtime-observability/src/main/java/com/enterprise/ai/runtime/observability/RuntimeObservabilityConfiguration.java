package com.enterprise.ai.runtime.observability;

import com.enterprise.ai.runtime.common.spi.StageObserver;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.tracing.Tracer;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Wires stage-level telemetry. */
@Configuration(proxyBeanMethods = false)
public class RuntimeObservabilityConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public RuntimeMetrics runtimeMetrics(MeterRegistry registry) {
        return new RuntimeMetrics(registry);
    }

    /**
     * The stage observer.
     *
     * <p>The tracer is resolved through an {@link ObjectProvider} so the service
     * still starts when tracing is disabled — a deployment that has Prometheus but
     * no trace collector is common, and metrics are worth having on their own.
     * With no tracer, stages are timed but not spanned.
     */
    @Bean
    @ConditionalOnMissingBean
    public StageObserver stageObserver(RuntimeMetrics metrics, ObjectProvider<Tracer> tracer) {
        Tracer resolved = tracer.getIfAvailable();
        return resolved == null
                ? new MetricsOnlyStageObserver(metrics)
                : new MicrometerStageObserver(metrics, resolved);
    }

    /** Records metrics without spans, for deployments with no trace collector. */
    static final class MetricsOnlyStageObserver implements StageObserver {

        private final RuntimeMetrics metrics;

        MetricsOnlyStageObserver(RuntimeMetrics metrics) {
            this.metrics = metrics;
        }

        @Override
        public void onStageCompleted(com.enterprise.ai.runtime.common.context.ExecutionContext context,
                                     String stage, java.time.Duration duration, Object token) {
            metrics.recordStage(context, stage, duration, "success");
        }

        @Override
        public void onStageFailed(com.enterprise.ai.runtime.common.context.ExecutionContext context,
                                  String stage, java.time.Duration duration, Throwable failure,
                                  Object token) {
            metrics.recordStage(context, stage, duration, "failure");
        }

        @Override
        public void onStageSkipped(com.enterprise.ai.runtime.common.context.ExecutionContext context,
                                   String stage, String reason) {
            metrics.recordStage(context, stage, java.time.Duration.ZERO, "skipped");
        }

        @Override
        public void onRequestCompleted(com.enterprise.ai.runtime.common.context.ExecutionContext context,
                                       java.time.Duration duration, String outcome) {
            metrics.recordRequest(context, duration, outcome);
            metrics.recordTokens(context);
            metrics.recordCost(context);
            if (!"success".equals(outcome)) {
                metrics.recordError(context, outcome);
            }
        }
    }
}
