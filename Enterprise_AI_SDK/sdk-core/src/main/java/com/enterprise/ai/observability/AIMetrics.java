package com.enterprise.ai.observability;

import com.enterprise.ai.api.ChatResponse;
import com.enterprise.ai.context.RequestContext;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.Timer;
import java.time.Duration;

/**
 * Micrometer instrumentation for every platform call.
 *
 * <p>The tag set is chosen so the two questions leadership actually asks can be
 * answered without a data pipeline: <em>what is this costing us</em>, sliced by
 * application, use case and model; and <em>is it working</em>, sliced by outcome
 * and failure type.
 *
 * <p>Deliberately excluded from tags: user id, session id, tenant id and prompt
 * content. Those are unbounded — putting them on a metric is how a monitoring
 * bill overtakes the AI bill. They stay on traces and the usage ledger, where
 * high-cardinality data belongs.
 */
public class AIMetrics {

    /** End-to-end duration of a platform call, including retries. */
    public static final String REQUEST_TIMER = "enterprise.ai.request.duration";

    /** Count of calls, tagged by outcome. */
    public static final String REQUEST_COUNTER = "enterprise.ai.requests";

    /** Tokens consumed, tagged by direction. */
    public static final String TOKEN_COUNTER = "enterprise.ai.tokens";

    /** Estimated spend, in the price catalog's currency. */
    public static final String COST_SUMMARY = "enterprise.ai.cost";

    /** Quality score reported by the evaluation service. */
    public static final String EVALUATION_SUMMARY = "enterprise.ai.evaluation.score";

    private final MeterRegistry registry;

    public AIMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    /**
     * Records a successful call.
     *
     * @param context  identity of the invocation
     * @param response the completed response
     */
    public void recordSuccess(RequestContext context, ChatResponse response) {
        Tags tags = baseTags(context)
                .and("profile", orUnknown(response.modelProfile()))
                .and("provider", orUnknown(response.provider()))
                .and("model", orUnknown(response.model()))
                .and("cached", String.valueOf(response.fromCache()));

        registry.timer(REQUEST_TIMER, tags.and("outcome", "success")).record(response.latency());
        Counter.builder(REQUEST_COUNTER).tags(tags.and("outcome", "success")).register(registry).increment();

        Counter.builder(TOKEN_COUNTER).tags(tags.and("direction", "input"))
                .register(registry).increment(response.usage().inputTokens());
        Counter.builder(TOKEN_COUNTER).tags(tags.and("direction", "output"))
                .register(registry).increment(response.usage().outputTokens());

        DistributionSummary.builder(COST_SUMMARY)
                .tags(tags.and("currency", response.cost().currency()))
                .baseUnit(response.cost().currency())
                .register(registry)
                .record(response.cost().totalCost().doubleValue());

        if (response.evaluationScore() != null) {
            DistributionSummary.builder(EVALUATION_SUMMARY)
                    .tags(tags)
                    .register(registry)
                    .record(response.evaluationScore());
        }
    }

    /**
     * Records a failed call.
     *
     * @param context   identity of the invocation
     * @param latency   how long the attempt took before failing
     * @param throwable the failure
     */
    public void recordFailure(RequestContext context, Duration latency, Throwable throwable) {
        // The exception's simple name is a bounded set (the SDK defines them), so it
        // is safe as a tag; the message is not, and is left to logs and traces.
        Tags tags = baseTags(context)
                .and("outcome", "failure")
                .and("error", throwable.getClass().getSimpleName());

        registry.timer(REQUEST_TIMER, tags).record(latency);
        Counter.builder(REQUEST_COUNTER).tags(tags).register(registry).increment();
    }

    private Tags baseTags(RequestContext context) {
        return Tags.of(
                "application", context.applicationId(),
                "use_case", context.useCase(),
                "environment", context.environment(),
                "region", context.region());
    }

    private static String orUnknown(String value) {
        return value == null || value.isBlank() ? "unknown" : value;
    }
}
