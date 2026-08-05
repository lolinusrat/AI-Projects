package com.enterprise.ai.runtime.observability;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.BudgetExceededException;
import com.enterprise.ai.runtime.common.testing.RuntimeFixtures;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.tracing.test.simple.SimpleTracer;
import java.math.BigDecimal;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class MicrometerStageObserverTest {

    private SimpleTracer tracer;
    private SimpleMeterRegistry registry;
    private MicrometerStageObserver observer;

    @BeforeEach
    void setUp() {
        tracer = new SimpleTracer();
        registry = new SimpleMeterRegistry();
        observer = new MicrometerStageObserver(new RuntimeMetrics(registry), tracer);
    }

    @Test
    @DisplayName("every stage becomes a span, named so a waterfall reads as the pipeline")
    void opensASpanPerStage() {
        ExecutionContext context = RuntimeFixtures.preparedContext();

        Object token = observer.onStageStarted(context, "inference");
        observer.onStageCompleted(context, "inference", Duration.ofMillis(120), token);

        assertThat(tracer.getSpans()).singleElement().satisfies(span -> {
            assertThat(span.getName()).isEqualTo("runtime.stage.inference");
            assertThat(span.getTags()).containsEntry("ai.application", "retail-dashboard");
            assertThat(span.getTags()).containsEntry("ai.prompt_version", "v3.1");
        });
    }

    @Test
    @DisplayName("a failed stage tags its span with the wire error type, not a Java class name")
    void tagsFailuresWithTheWireErrorType() {
        // So a trace search uses the same vocabulary as the API and the ledger.
        ExecutionContext context = RuntimeFixtures.preparedContext();

        Object token = observer.onStageStarted(context, "budget");
        observer.onStageFailed(context, "budget", Duration.ofMillis(3),
                new BudgetExceededException("tenant:acme:2026-08", new BigDecimal("412.50"),
                        new BigDecimal("400.00"), "cost"), token);

        assertThat(tracer.getSpans()).singleElement().satisfies(span ->
                assertThat(span.getTags()).containsEntry("error.type", "budget_exceeded"));
        assertThat(registry.get(RuntimeMetrics.STAGE_DURATION)
                .tag("status", "failure").timer().count()).isEqualTo(1);
    }

    @Test
    @DisplayName("an untyped failure falls back to its class name rather than losing the tag")
    void tagsUntypedFailures() {
        ExecutionContext context = RuntimeFixtures.preparedContext();

        Object token = observer.onStageStarted(context, "inference");
        observer.onStageFailed(context, "inference", Duration.ofMillis(1),
                new IllegalStateException("boom"), token);

        assertThat(tracer.getSpans()).singleElement().satisfies(span ->
                assertThat(span.getTags()).containsEntry("error.type", "IllegalStateException"));
    }

    @Test
    void recordsRequestCompletionMetrics() {
        ExecutionContext context = RuntimeFixtures.preparedContext();
        context.addTokenUsage(new com.enterprise.ai.runtime.common.model.TokenUsage(100, 20, 5));
        context.addCost(new com.enterprise.ai.runtime.common.model.Cost(
                new BigDecimal("0.01"), new BigDecimal("0.02"), "USD"));
        context.putMetadata("cache", "hit");

        observer.onRequestCompleted(context, Duration.ofMillis(300), "success");

        assertThat(registry.get(RuntimeMetrics.REQUEST_DURATION).timer().count()).isEqualTo(1);
        assertThat(registry.get(RuntimeMetrics.TOKENS).tag("type", "input").counter().count())
                .isEqualTo(100.0d);
        assertThat(registry.get(RuntimeMetrics.COST).counter().count()).isEqualTo(0.03d);
        assertThat(registry.get(RuntimeMetrics.CACHE_LOOKUPS)
                .tag("result", "hit").counter().count()).isEqualTo(1.0d);
    }

    @Test
    void recordsErrorsOnFailedRequests() {
        ExecutionContext context = RuntimeFixtures.preparedContext();
        observer.onRequestCompleted(context, Duration.ofMillis(10), "guardrail_violation");

        assertThat(registry.get(RuntimeMetrics.ERRORS)
                .tag("type", "guardrail_violation").counter().count()).isEqualTo(1.0d);
    }

    @Test
    void recordsSkippedStages() {
        ExecutionContext context = RuntimeFixtures.preparedContext();
        observer.onStageSkipped(context, "retrieval", "not_applicable");

        assertThat(registry.get(RuntimeMetrics.STAGE_DURATION)
                .tag("stage", "retrieval").tag("status", "skipped").timer().count()).isEqualTo(1);
    }

    @Test
    @DisplayName("a broken observer never fails the request it was only meant to describe")
    void swallowsItsOwnFailures() {
        // A telemetry change must not be able to cause an outage.
        RuntimeMetrics exploding = new RuntimeMetrics(new SimpleMeterRegistry()) {
            @Override
            public void recordStage(ExecutionContext context, String stage,
                                    Duration duration, String status) {
                throw new IllegalStateException("meter registry exploded");
            }
        };
        MicrometerStageObserver fragile = new MicrometerStageObserver(exploding, tracer);
        ExecutionContext context = RuntimeFixtures.preparedContext();

        // None of these should throw.
        Object token = fragile.onStageStarted(context, "inference");
        fragile.onStageCompleted(context, "inference", Duration.ofMillis(1), token);
        fragile.onStageFailed(context, "inference", Duration.ofMillis(1),
                new RuntimeException("x"), token);
        fragile.onStageSkipped(context, "inference", "reason");
    }

    @Test
    @DisplayName("a null token — from a tracer that could not start a span — is handled")
    void toleratesAMissingSpan() {
        ExecutionContext context = RuntimeFixtures.preparedContext();

        observer.onStageCompleted(context, "inference", Duration.ofMillis(1), null);
        observer.onStageFailed(context, "inference", Duration.ofMillis(1),
                new RuntimeException("x"), null);

        assertThat(registry.get(RuntimeMetrics.STAGE_DURATION)
                .tag("stage", "inference").timers()).isNotEmpty();
    }
}
