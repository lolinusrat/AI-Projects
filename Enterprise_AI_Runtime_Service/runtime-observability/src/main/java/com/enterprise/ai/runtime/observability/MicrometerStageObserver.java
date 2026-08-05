package com.enterprise.ai.runtime.observability;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.RuntimeServiceException;
import com.enterprise.ai.runtime.common.spi.StageObserver;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Turns every execution stage into a metric and a span.
 *
 * <p>Implemented as an observer rather than as instrumentation inside the
 * orchestrator so that the orchestrator compiles against nothing but the shared
 * kernel: no Micrometer, no OpenTelemetry, and no meter registry needed to
 * construct one in a unit test.
 *
 * <p>Every method here swallows its own failures. An observer that throws would
 * fail the request it was only supposed to describe, which is a spectacular way
 * for a telemetry change to cause an outage.
 */
public class MicrometerStageObserver implements StageObserver {

    private static final Logger log = LoggerFactory.getLogger(MicrometerStageObserver.class);

    private final RuntimeMetrics metrics;
    private final Tracer tracer;

    public MicrometerStageObserver(RuntimeMetrics metrics, Tracer tracer) {
        this.metrics = metrics;
        this.tracer = tracer;
    }

    @Override
    public Object onStageStarted(ExecutionContext context, String stage) {
        try {
            Span span = tracer.nextSpan().name("runtime.stage." + stage);
            context.asAttributes().forEach(span::tag);
            return span.start();
        } catch (RuntimeException e) {
            log.debug("could not start a span for stage {}: {}", stage, e.toString());
            return null;
        }
    }

    @Override
    public void onStageCompleted(ExecutionContext context, String stage, Duration duration, Object token) {
        safely(() -> {
            metrics.recordStage(context, stage, duration, "success");
            end(token, null);
        });
    }

    @Override
    public void onStageFailed(ExecutionContext context, String stage, Duration duration,
                              Throwable failure, Object token) {
        safely(() -> {
            metrics.recordStage(context, stage, duration, "failure");
            end(token, failure);
        });
    }

    @Override
    public void onStageSkipped(ExecutionContext context, String stage, String reason) {
        // Recorded as a zero-duration "skipped" sample rather than not recorded at
        // all. A stage that silently stops appearing looks identical to a stage
        // that was never configured, and telling those apart is the whole question
        // when someone asks why guardrails did not run.
        safely(() -> metrics.recordStage(context, stage, Duration.ZERO, "skipped"));
    }

    @Override
    public void onRequestCompleted(ExecutionContext context, Duration duration, String outcome) {
        safely(() -> {
            metrics.recordRequest(context, duration, outcome);
            metrics.recordTokens(context);
            metrics.recordCost(context);
            if (context.metadata().containsKey("cache")) {
                metrics.recordCacheLookup(context, true);
            }
            if (!"success".equals(outcome)) {
                metrics.recordError(context, outcome);
            }
        });
    }

    private void end(Object token, Throwable failure) {
        if (token instanceof Span span) {
            if (failure != null) {
                span.error(failure);
                // The wire error type, not the Java class name, so a trace search
                // uses the same vocabulary as the API and the usage ledger.
                span.tag("error.type", failure instanceof RuntimeServiceException typed
                        ? typed.errorType() : failure.getClass().getSimpleName());
            }
            span.end();
        }
    }

    private void safely(Runnable action) {
        try {
            action.run();
        } catch (RuntimeException e) {
            log.debug("telemetry failed and was suppressed: {}", e.toString());
        }
    }
}
