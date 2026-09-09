package com.enterprise.ai.guardrail.observability;

import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import com.enterprise.ai.guardrail.common.spi.GuardrailRule;
import io.micrometer.tracing.Span;
import io.micrometer.tracing.Tracer;
import reactor.core.publisher.Mono;

/**
 * Puts each detector on the trace.
 *
 * <p>The value is diagnostic and specific: when the Runtime Service reports that a
 * request took 900ms, the question is which detector spent it, and a single span
 * covering "guardrails" cannot answer that. A span per detector turns
 * "guardrails are slow" into "the groundedness check spends 600ms on requests with
 * more than eight retrieved documents", which is a fixable statement.
 *
 * <h2>What goes on a span and what does not</h2>
 *
 * <p>Tags carry the detector, the check, the outcome and the severity. They do not
 * carry the prompt, the response, the matched text, or the evidence reasons.
 * Traces are sampled into systems with broad read access and long retention, and
 * frequently forwarded to a vendor — a span attribute holding the credential a
 * detector just found would be a leak with a longer half-life than the original.
 */
public class GuardrailTracing {

    private static final String SPAN_PREFIX = "guardrail.";

    private final Tracer tracer;

    public GuardrailTracing(Tracer tracer) {
        this.tracer = tracer;
    }

    /**
     * Wraps a detector's execution in a span.
     *
     * <p>Span lifecycle is tied to the {@code Mono}, not to the calling thread.
     * Detectors run on schedulers and complete on arbitrary threads, so a
     * try-with-resources around the subscribe call would end the span before the
     * work it is measuring — recording a few microseconds of assembly time and
     * calling it the detector's latency.
     */
    public Mono<GuardrailResult> trace(GuardrailRule rule, GuardrailExecutionContext context,
                                       Mono<GuardrailResult> execution) {
        return Mono.deferContextual(contextView -> {
            Span span = tracer.nextSpan()
                    .name(SPAN_PREFIX + rule.check().name().toLowerCase(java.util.Locale.ROOT))
                    .tag("guardrail.id", rule.id())
                    .tag("guardrail.check", rule.check().name())
                    .tag("guardrail.phase", context.phase().name())
                    .tag("guardrail.profile", context.guardrailProfileId())
                    .start();

            return execution
                    .doOnNext(result -> {
                        span.tag("guardrail.status", result.status().name());
                        span.tag("guardrail.decision", result.decision().name());
                        span.tag("guardrail.severity", result.severity().name());
                        span.tag("guardrail.findings", String.valueOf(result.evidence().size()));
                    })
                    .doOnError(span::error)
                    .doFinally(signal -> span.end());
        });
    }

    /** Wraps a whole phase in a span. */
    public <T> Mono<T> tracePhase(GuardrailExecutionContext context, Mono<T> execution) {
        return Mono.defer(() -> {
            Span span = tracer.nextSpan()
                    .name(SPAN_PREFIX + "pipeline." + context.phase().wireName())
                    .tag("guardrail.profile", context.guardrailProfileId())
                    .tag("guardrail.policy.version", String.valueOf(context.policyVersion()))
                    .start();

            return execution
                    .doOnError(span::error)
                    .doFinally(signal -> span.end());
        });
    }
}
