package com.enterprise.ai.runtime.observability;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.model.Cost;
import com.enterprise.ai.runtime.common.model.TokenUsage;
import com.enterprise.ai.runtime.common.spi.StageObserver;
import com.enterprise.ai.runtime.common.testing.RuntimeFixtures;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.math.BigDecimal;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RuntimeMetricsTest {

    private SimpleMeterRegistry registry;
    private RuntimeMetrics metrics;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        metrics = new RuntimeMetrics(registry);
    }

    @Test
    void recordsRequestDuration() {
        metrics.recordRequest(RuntimeFixtures.preparedContext(), Duration.ofMillis(250), "success");

        assertThat(registry.get(RuntimeMetrics.REQUEST_DURATION)
                .tag("outcome", "success").timer().count()).isEqualTo(1);
    }

    @Test
    @DisplayName("stage timings are what make a latency regression diagnosable")
    void recordsStageDuration() {
        ExecutionContext context = RuntimeFixtures.preparedContext();
        metrics.recordStage(context, "retrieval", Duration.ofMillis(80), "success");
        metrics.recordStage(context, "inference", Duration.ofMillis(900), "success");

        // An end-to-end timer says requests got slower. This says it was retrieval.
        assertThat(registry.get(RuntimeMetrics.STAGE_DURATION)
                .tag("stage", "retrieval").timer().count()).isEqualTo(1);
        assertThat(registry.get(RuntimeMetrics.STAGE_DURATION)
                .tag("stage", "inference").timer().count()).isEqualTo(1);
    }

    @Test
    @DisplayName("tokens are split by type, because cached input tokens price differently")
    void recordsTokensByType() {
        ExecutionContext context = RuntimeFixtures.preparedContext();
        context.addTokenUsage(new TokenUsage(1000, 200, 400));

        metrics.recordTokens(context);

        assertThat(registry.get(RuntimeMetrics.TOKENS).tag("type", "input").counter().count())
                .isEqualTo(1000.0d);
        assertThat(registry.get(RuntimeMetrics.TOKENS).tag("type", "output").counter().count())
                .isEqualTo(200.0d);
        // Without the split, a prompt-caching improvement is invisible.
        assertThat(registry.get(RuntimeMetrics.TOKENS).tag("type", "cached_input").counter().count())
                .isEqualTo(400.0d);
    }

    @Test
    void recordsCost() {
        ExecutionContext context = RuntimeFixtures.preparedContext();
        context.addCost(new Cost(new BigDecimal("0.01"), new BigDecimal("0.02"), "USD"));

        metrics.recordCost(context);

        assertThat(registry.get(RuntimeMetrics.COST).counter().count()).isEqualTo(0.03d);
    }

    @Test
    void recordsCacheOutcomeAndErrors() {
        ExecutionContext context = RuntimeFixtures.preparedContext();
        metrics.recordCacheLookup(context, true);
        metrics.recordError(context, "budget_exceeded");

        assertThat(registry.get(RuntimeMetrics.CACHE_LOOKUPS)
                .tag("result", "hit").counter().count()).isEqualTo(1.0d);
        assertThat(registry.get(RuntimeMetrics.ERRORS)
                .tag("type", "budget_exceeded").counter().count()).isEqualTo(1.0d);
    }

    @Test
    @DisplayName("no meter carries an unbounded tag")
    void keepsCardinalityBounded() {
        ExecutionContext context = RuntimeFixtures.preparedContext();
        metrics.recordRequest(context, Duration.ofMillis(10), "success");
        metrics.recordStage(context, "inference", Duration.ofMillis(10), "success");
        metrics.recordTokens(context);
        metrics.recordCost(context);

        // tenant, user, session, request id, prompt id and model each create a new
        // time series forever. They belong on traces and the ledger, not here.
        for (Meter meter : registry.getMeters()) {
            assertThat(meter.getId().getTags()).extracting(io.micrometer.core.instrument.Tag::getKey)
                    .doesNotContain("tenant", "user", "user_id", "session", "request_id",
                            "prompt_id", "model", "trace_id");
        }
    }

    @Test
    @DisplayName("the observer records a skipped stage rather than omitting it silently")
    void observerRecordsSkippedStages() {
        StageObserver observer =
                new RuntimeObservabilityConfiguration.MetricsOnlyStageObserver(metrics);
        ExecutionContext context = RuntimeFixtures.preparedContext();

        observer.onStageSkipped(context, "retrieval", "not_applicable");

        // A stage that stops appearing looks identical to one never configured.
        assertThat(registry.get(RuntimeMetrics.STAGE_DURATION)
                .tag("stage", "retrieval").tag("status", "skipped").timer().count()).isEqualTo(1);
    }

    @Test
    void observerRecordsCompletionAndFailure() {
        StageObserver observer =
                new RuntimeObservabilityConfiguration.MetricsOnlyStageObserver(metrics);
        ExecutionContext context = RuntimeFixtures.preparedContext();

        observer.onStageCompleted(context, "inference", Duration.ofMillis(50), null);
        observer.onStageFailed(context, "evaluation", Duration.ofMillis(5),
                new IllegalStateException("boom"), null);
        observer.onRequestCompleted(context, Duration.ofMillis(100), "provider_error");

        assertThat(registry.get(RuntimeMetrics.STAGE_DURATION)
                .tag("stage", "inference").tag("status", "success").timer().count()).isEqualTo(1);
        assertThat(registry.get(RuntimeMetrics.STAGE_DURATION)
                .tag("stage", "evaluation").tag("status", "failure").timer().count()).isEqualTo(1);
        assertThat(registry.get(RuntimeMetrics.ERRORS)
                .tag("type", "provider_error").counter().count()).isEqualTo(1.0d);
    }

    @Test
    @DisplayName("the no-op observer is safe to call for every callback")
    void noOpObserverDoesNothing() {
        ExecutionContext context = RuntimeFixtures.preparedContext();
        StageObserver.NO_OP.onStageStarted(context, "stage");
        StageObserver.NO_OP.onStageCompleted(context, "stage", Duration.ZERO, null);
        StageObserver.NO_OP.onStageFailed(context, "stage", Duration.ZERO, new RuntimeException(), null);
        StageObserver.NO_OP.onStageSkipped(context, "stage", "reason");
        StageObserver.NO_OP.onRequestCompleted(context, Duration.ZERO, "success");

        assertThat(registry.getMeters()).isEmpty();
    }
}
