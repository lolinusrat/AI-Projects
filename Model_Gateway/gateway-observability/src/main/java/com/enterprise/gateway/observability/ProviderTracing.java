package com.enterprise.gateway.observability;

import com.enterprise.gateway.common.model.CostEstimate;
import com.enterprise.gateway.common.model.TokenUsage;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import java.util.Objects;
import org.springframework.lang.Nullable;
import reactor.core.publisher.Mono;

/**
 * Wraps each provider invocation in its own span.
 *
 * <p>A gateway request that failed over twice is one trace with three provider
 * spans, and being able to see that at a glance is most of the operational
 * value of tracing here. A single span covering the whole request would show
 * four seconds of latency with no indication that three seconds of it was two
 * dead providers.
 *
 * <p>Spans carry the high-cardinality attribution that metrics deliberately
 * exclude — tenant, application, request id — because a tracing backend is
 * built for exactly that and a time-series database is not.
 *
 * <p>Prompt and completion text are never attached. They are user content, and
 * a trace is a place many people can read.
 */
public class ProviderTracing {

    /** Span name for a provider invocation. */
    public static final String SPAN_NAME = "model-gateway.provider";

    private final Tracer tracer;

    public ProviderTracing(Tracer tracer) {
        this.tracer = Objects.requireNonNull(tracer, "tracer must not be null");
    }

    /**
     * Runs a provider call inside a child span.
     *
     * <p>The span is created on subscription and closed on termination, so it
     * measures the actual call rather than the time taken to assemble the
     * pipeline that describes it — the classic reactive tracing mistake, which
     * yields spans of a few microseconds regardless of what the provider did.
     */
    public <T> Mono<T> trace(String providerId, String deploymentId, String model,
                             String operation, Mono<T> call) {
        return Mono.deferContextual(context -> {
            Span span = tracer.nextSpan()
                    .name(SPAN_NAME)
                    .tag("gen_ai.system", providerId)
                    .tag("gen_ai.request.model", model)
                    .tag("gateway.deployment", deploymentId)
                    .tag("gateway.operation", operation)
                    .start();

            return call
                    .doOnSuccess(result -> span.tag("gateway.outcome", "success"))
                    .doOnError(error -> {
                        span.tag("gateway.outcome", "failure");
                        span.error(error);
                    })
                    .doFinally(signal -> span.end());
        });
    }

    /** Attaches request attribution to the current span. */
    public void tagAttribution(@Nullable String tenantId, String applicationId,
                               @Nullable String useCase, String requestId) {
        Span span = tracer.currentSpan();
        if (span == null) {
            return;
        }
        span.tag("gateway.application", applicationId);
        span.tag("gateway.request_id", requestId);
        if (tenantId != null) {
            span.tag("gateway.tenant", tenantId);
        }
        if (useCase != null) {
            span.tag("gateway.use_case", useCase);
        }
    }

    /** Attaches the accounting outcome to the current span, using OpenTelemetry's GenAI attributes. */
    public void tagUsage(TokenUsage usage, @Nullable CostEstimate cost) {
        Span span = tracer.currentSpan();
        if (span == null) {
            return;
        }
        span.tag("gen_ai.usage.input_tokens", String.valueOf(usage.inputTokens()));
        span.tag("gen_ai.usage.output_tokens", String.valueOf(usage.outputTokens()));
        if (usage.cachedInputTokens() > 0) {
            span.tag("gen_ai.usage.cached_input_tokens", String.valueOf(usage.cachedInputTokens()));
        }
        if (cost != null) {
            span.tag("gateway.cost.total", cost.totalCost().toPlainString());
            span.tag("gateway.cost.currency", cost.currency());
        }
    }
}
