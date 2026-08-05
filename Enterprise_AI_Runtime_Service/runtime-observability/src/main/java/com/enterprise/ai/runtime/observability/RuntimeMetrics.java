package com.enterprise.ai.runtime.observability;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;

/**
 * The service's meters.
 *
 * <h2>Cardinality</h2>
 *
 * <p>The tag set is deliberately small and deliberately bounded: application,
 * use case, environment, region, plus a stage or outcome. Tenant, user, session,
 * request id, prompt id and model are <strong>not</strong> tags. They are
 * unbounded — a new tenant or a new prompt creates a new time series forever —
 * and putting them on metrics is the single most reliable way to make an
 * observability bill overtake the AI bill it was meant to help control.
 *
 * <p>Those dimensions are not lost. They travel on spans and on the usage ledger
 * row, which are storage designed for high-cardinality data. The rule is:
 * metrics answer "is it healthy and how fast", traces and the ledger answer
 * "which request, whose, and why".
 */
public class RuntimeMetrics {

    public static final String REQUEST_DURATION = "runtime.request.duration";
    public static final String STAGE_DURATION = "runtime.stage.duration";
    public static final String TOKENS = "runtime.tokens";
    public static final String COST = "runtime.cost";
    public static final String CACHE_LOOKUPS = "runtime.cache.lookups";
    public static final String ERRORS = "runtime.errors";

    private final MeterRegistry registry;

    public RuntimeMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    /** Records the end-to-end duration of a request. */
    public void recordRequest(ExecutionContext context, Duration duration, String outcome) {
        Timer.builder(REQUEST_DURATION)
                .description("End-to-end duration of a runtime execution")
                .tags(baseTags(context))
                .tag("outcome", outcome)
                .tag("streaming", Boolean.toString(context.isStreaming()))
                .register(registry)
                .record(duration);
    }

    /**
     * Records one stage's duration.
     *
     * <p>Per-stage timing is what makes a latency regression diagnosable. A single
     * end-to-end timer tells you requests got slower; a stage breakdown tells you
     * it was retrieval, and that the gateway is fine.
     */
    public void recordStage(ExecutionContext context, String stage, Duration duration, String status) {
        Timer.builder(STAGE_DURATION)
                .description("Duration of one execution stage")
                .tags(baseTags(context))
                .tag("stage", stage)
                .tag("status", status)
                .register(registry)
                .record(duration);
    }

    /**
     * Records token consumption.
     *
     * <p>Split by type because they price differently: cached input tokens cost a
     * fraction of uncached ones, and a total that hides the split makes a
     * prompt-caching improvement invisible.
     */
    public void recordTokens(ExecutionContext context) {
        Tags tags = baseTags(context);
        increment(TOKENS, tags.and("type", "input"), context.tokenUsage().inputTokens());
        increment(TOKENS, tags.and("type", "output"), context.tokenUsage().outputTokens());
        increment(TOKENS, tags.and("type", "cached_input"), context.tokenUsage().cachedInputTokens());
    }

    /**
     * Records cost.
     *
     * <p>A double here, unlike the ledger's {@link java.math.BigDecimal}. Meters
     * are doubles by definition, and this figure is for dashboards and alerts —
     * "spend is up 40% this hour" — not for an invoice. The ledger remains the
     * authority anything financial reads.
     */
    public void recordCost(ExecutionContext context) {
        Counter.builder(COST)
                .description("Cost attributed to runtime executions")
                .baseUnit(context.cost().currency())
                .tags(baseTags(context))
                .register(registry)
                .increment(context.cost().totalCost().doubleValue());
    }

    /** Records a response cache lookup. */
    public void recordCacheLookup(ExecutionContext context, boolean hit) {
        Counter.builder(CACHE_LOOKUPS)
                .description("Response cache lookups")
                .tags(baseTags(context))
                .tag("result", hit ? "hit" : "miss")
                .register(registry)
                .increment();
    }

    /** Records a failure, tagged by the error type the caller would have received. */
    public void recordError(ExecutionContext context, String errorType) {
        Counter.builder(ERRORS)
                .description("Failed runtime executions")
                .tags(baseTags(context))
                .tag("type", errorType)
                .register(registry)
                .increment();
    }

    private void increment(String name, Tags tags, long amount) {
        if (amount > 0) {
            Counter.builder(name).tags(tags).register(registry).increment(amount);
        }
    }

    private Tags baseTags(ExecutionContext context) {
        return Tags.of(
                "application", context.application(),
                "use_case", context.useCase(),
                "environment", context.environment(),
                "region", context.region());
    }
}
