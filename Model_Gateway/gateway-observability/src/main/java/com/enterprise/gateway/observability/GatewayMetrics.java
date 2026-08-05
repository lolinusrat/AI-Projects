package com.enterprise.gateway.observability;

import com.enterprise.gateway.common.model.CostEstimate;
import com.enterprise.gateway.common.model.TokenUsage;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.TimeUnit;

/**
 * Every metric the gateway publishes.
 *
 * <p>Centralised so that names and tag sets are decided once. Metrics scattered
 * across the classes that emit them drift into {@code gateway.provider.latency}
 * in one place and {@code gateway.providerLatency} in another, and a dashboard
 * built on the first silently misses half the traffic.
 *
 * <h2>What is deliberately not a tag</h2>
 *
 * <p>Tenant, user, session and request ids never appear here. Every one of them
 * is unbounded, and an unbounded tag multiplies into a new time series per
 * distinct value — which is how a monitoring bill quietly overtakes the AI bill
 * it was bought to watch. Those identifiers travel on traces and on the usage
 * ledger, both of which are built to hold high-cardinality data.
 *
 * <p>{@code model} <em>is</em> a tag, and is bounded in practice: an enterprise
 * has tens of models, not millions, and cost-per-model is the single question
 * this data is most often asked.
 */
public class GatewayMetrics {

    /** End-to-end duration of a gateway request, failover included. */
    public static final String REQUEST_DURATION = "enterprise.gateway.request.duration";

    /** Duration of one provider call. */
    public static final String PROVIDER_LATENCY = "enterprise.gateway.provider.latency";

    /** Provider calls made, tagged by outcome. */
    public static final String PROVIDER_CALLS = "enterprise.gateway.provider.calls";

    /** Failures by error code, the first place to look during an incident. */
    public static final String ERRORS = "enterprise.gateway.errors";

    /** Tokens consumed, tagged by kind. */
    public static final String TOKENS = "enterprise.gateway.tokens";

    /** Spend, in the catalog's currency. */
    public static final String COST = "enterprise.gateway.cost";

    /** Requests served by something other than the profile's first choice. */
    public static final String FAILOVERS = "enterprise.gateway.failovers";

    /** Requests refused by a limiter, tagged by which one. */
    public static final String RATE_LIMITED = "enterprise.gateway.rate.limited";

    /** Wall-clock duration of a stream, first byte to last. */
    public static final String STREAM_DURATION = "enterprise.gateway.stream.duration";

    /** Calls whose usage the gateway had to estimate because the provider reported none. */
    public static final String USAGE_ESTIMATED = "enterprise.gateway.usage.estimated";

    /** Calls against a model with no catalogued price. */
    public static final String UNPRICED = "enterprise.gateway.cost.unpriced";

    private final MeterRegistry registry;

    public GatewayMetrics(MeterRegistry registry) {
        this.registry = Objects.requireNonNull(registry, "registry must not be null");
    }

    /** Records a completed gateway request. */
    public void recordRequest(String modelProfile, String providerId, String model,
                              String outcome, Duration duration) {
        Timer.builder(REQUEST_DURATION)
                .tags(Tags.of("profile", modelProfile, "provider", providerId,
                        "model", model, "outcome", outcome))
                .register(registry)
                .record(duration);
    }

    /** Records one provider call, successful or not. */
    public void recordProviderCall(String providerId, String deploymentId, String model,
                                   String outcome, Duration latency) {
        Tags tags = Tags.of("provider", providerId, "deployment", deploymentId,
                "model", model, "outcome", outcome);
        Timer.builder(PROVIDER_LATENCY).tags(tags).register(registry).record(latency);
        Counter.builder(PROVIDER_CALLS).tags(tags).register(registry).increment();
    }

    /** Records a failure by its gateway error code. */
    public void recordError(String providerId, String errorCode) {
        Counter.builder(ERRORS)
                .tags("provider", providerId, "code", errorCode)
                .register(registry)
                .increment();
    }

    /**
     * Records token consumption, split by kind.
     *
     * <p>Split rather than summed because input, output and cached tokens have
     * prices that differ by an order of magnitude. A single "tokens" counter
     * cannot answer why a bill moved, which is the only question anyone asks of
     * it.
     */
    public void recordTokens(String providerId, String model, TokenUsage usage) {
        Tags base = Tags.of("provider", providerId, "model", model);
        increment(TOKENS, base.and("kind", "input"), usage.billableInputTokens());
        increment(TOKENS, base.and("kind", "cached_input"), usage.cachedInputTokens());
        increment(TOKENS, base.and("kind", "output"), usage.outputTokens());
        increment(TOKENS, base.and("kind", "reasoning"), usage.reasoningTokens());
        increment(TOKENS, base.and("kind", "cache_write"), usage.cacheWriteTokens());
    }

    /** Records spend. */
    public void recordCost(CostEstimate cost) {
        Counter.builder(COST)
                .tags("provider", cost.provider(), "model", cost.model(), "currency", cost.currency())
                .register(registry)
                .increment(cost.totalCost().doubleValue());
    }

    /** Records that a model had no catalogued price. */
    public void recordUnpriced(String providerId, String model) {
        Counter.builder(UNPRICED)
                .tags("provider", providerId, "model", model)
                .register(registry)
                .increment();
    }

    /** Records that usage was estimated rather than reported. */
    public void recordEstimatedUsage(String providerId, String model) {
        Counter.builder(USAGE_ESTIMATED)
                .tags("provider", providerId, "model", model)
                .register(registry)
                .increment();
    }

    /** Records a request that fell over from one deployment to another. */
    public void recordFailover(String modelProfile, String from, String to) {
        Counter.builder(FAILOVERS)
                .tags("profile", modelProfile, "from", from, "to", to)
                .register(registry)
                .increment();
    }

    /** Records a refusal by a limiter. */
    public void recordRateLimited(String scope, String deploymentId) {
        Counter.builder(RATE_LIMITED)
                .tags("scope", scope, "deployment", deploymentId)
                .register(registry)
                .increment();
    }

    /** Records the wall-clock duration of a completed stream. */
    public void recordStream(String providerId, String model, Duration duration) {
        Timer.builder(STREAM_DURATION)
                .tags("provider", providerId, "model", model)
                .register(registry)
                .record(duration.toMillis(), TimeUnit.MILLISECONDS);
    }

    private void increment(String name, Tags tags, long amount) {
        if (amount > 0) {
            Counter.builder(name).tags(tags).register(registry).increment(amount);
        }
    }
}
