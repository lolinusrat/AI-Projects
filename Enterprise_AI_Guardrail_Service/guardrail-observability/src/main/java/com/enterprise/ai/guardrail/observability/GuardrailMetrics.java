package com.enterprise.ai.guardrail.observability;

import com.enterprise.ai.guardrail.common.context.RequestIdentity;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Phase;
import com.enterprise.ai.guardrail.common.result.GuardrailEvaluation;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.Timer;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * What this service measures about itself.
 *
 * <h2>Cardinality is the design constraint</h2>
 *
 * <p>The tempting tag set — tenant, application, use case, user, profile, policy
 * version, detector, decision, severity — multiplies out to millions of time
 * series in a company of any size, and the first symptom is not a bad dashboard
 * but a metrics backend that stops accepting writes. So the tags here are chosen
 * against a hard rule: <strong>every tag must have a bounded, slow-moving set of
 * values</strong>.
 *
 * <p>Tenant, application and use case qualify — they change when someone onboards a
 * team. User and session do not, and are deliberately absent; those questions are
 * answered from the audit store, which is indexed for exactly that lookup. Policy
 * version is absent for a subtler reason: it moves on every publication, so
 * tagging with it means a permanent slow leak of dead series, one per version ever
 * published.
 *
 * <h2>Why false positives are counted here</h2>
 *
 * <p>{@link #recordFalsePositive} exists because a guardrail's true error rate is
 * invisible from inside it. A detector reports what it found; whether it was right
 * comes back later, from an operator reviewing a blocked request or a customer
 * complaint. Without a channel for that feedback, a detector's false-positive rate
 * is unknowable, and an unmeasurable detector cannot be tuned — it can only be
 * switched off after enough people complain.
 */
public class GuardrailMetrics {

    private static final String PREFIX = "guardrail.";

    private final MeterRegistry registry;
    private final ConcurrentMap<String, Timer> ruleTimers = new ConcurrentHashMap<>();

    public GuardrailMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    /** Records one completed evaluation. */
    public void recordEvaluation(RequestIdentity identity, GuardrailEvaluation evaluation) {
        Tags dimensions = dimensionsOf(identity)
                .and("phase", evaluation.phase().name())
                .and("decision", evaluation.decision().name());

        Timer.builder(PREFIX + "evaluation.duration")
                .description("Wall-clock time for one phase of guardrail evaluation")
                .tags(dimensions)
                // Percentile histogram rather than pre-computed percentiles: this
                // service is horizontally scaled, and averaging a p99 across
                // instances produces a number that is not a percentile of anything.
                // Histograms aggregate correctly at query time.
                .publishPercentileHistogram()
                .register(registry)
                .record(evaluation.duration());

        Counter.builder(PREFIX + "decisions")
                .description("Guardrail decisions by outcome")
                .tags(dimensions)
                .tag("severity", evaluation.severity().name())
                .register(registry)
                .increment();

        if (evaluation.degraded()) {
            Counter.builder(PREFIX + "evaluations.degraded")
                    .description("Evaluations where at least one detector did not complete")
                    .tags(dimensionsOf(identity).and("phase", evaluation.phase().name()))
                    .register(registry)
                    .increment();
        }

        recordDetectors(identity, evaluation);
    }

    private void recordDetectors(RequestIdentity identity, GuardrailEvaluation evaluation) {
        for (GuardrailResult result : evaluation.results()) {
            Tags detectorTags = Tags.of(
                    Tag.of("guardrail", result.guardrailId()),
                    Tag.of("check", result.check().name()),
                    Tag.of("status", result.status().name()));

            // Detector timings carry no tenant dimension on purpose. A detector's
            // latency is a property of the detector and the input size, not of who
            // sent it, and multiplying this timer by the tenant count would be the
            // largest single contributor to cardinality in the service.
            ruleTimers.computeIfAbsent(
                            result.guardrailId() + "|" + result.status().name(),
                            key -> Timer.builder(PREFIX + "rule.duration")
                                    .description("Execution time of one detector")
                                    .tags(detectorTags)
                                    .publishPercentileHistogram()
                                    .register(registry))
                    .record(result.duration());

            if (result.completed() && result.hasEvidence()) {
                Counter.builder(PREFIX + "violations")
                        .description("Findings by detector and severity")
                        .tags(dimensionsOf(identity))
                        .tag("check", result.check().name())
                        .tag("guardrail", result.guardrailId())
                        .tag("severity", result.severity().name())
                        .register(registry)
                        .increment();
            }
            if (result.failedToComplete()) {
                Counter.builder(PREFIX + "rule.failures")
                        .description("Detectors that errored or timed out")
                        .tag("guardrail", result.guardrailId())
                        .tag("status", result.status().name())
                        .register(registry)
                        .increment();
            }
        }
    }

    /** Counts spans removed by redaction. */
    public void recordRedaction(RequestIdentity identity, Phase phase, int spans) {
        Counter.builder(PREFIX + "redactions")
                .description("Spans removed from responses")
                .tags(dimensionsOf(identity).and("phase", phase.name()))
                .register(registry)
                .increment(spans);
    }

    /** Counts decisions held for human approval. */
    public void recordApprovalRequired(RequestIdentity identity, Phase phase) {
        Counter.builder(PREFIX + "approvals.required")
                .description("Decisions escalated to human approval")
                .tags(dimensionsOf(identity).and("phase", phase.name()))
                .register(registry)
                .increment();
    }

    /**
     * Records an operator's judgement that a finding was wrong.
     *
     * <p>Fed from the review workflow, not from the request path. See the class
     * comment: without this the service can report how often it fired and never how
     * often it was right.
     */
    public void recordFalsePositive(String guardrailId, String ruleId) {
        Counter.builder(PREFIX + "false.positives")
                .description("Findings an operator marked incorrect on review")
                .tag("guardrail", guardrailId)
                .tag("rule", ruleId == null ? "unknown" : ruleId)
                .register(registry)
                .increment();
    }

    /** Counts policy resolutions by outcome. */
    public void recordPolicyResolution(String profileId, String outcome) {
        Counter.builder(PREFIX + "policy.resolutions")
                .description("Guardrail policy resolutions by outcome")
                .tag("profile", profileId == null ? "unknown" : profileId)
                .tag("outcome", outcome)
                .register(registry)
                .increment();
    }

    /** Tracks the evidence buffer, so a failing audit store is visible before it drops records. */
    public void bindEvidenceBuffer(java.util.function.Supplier<Number> buffered,
                                   java.util.function.Supplier<Number> dropped) {
        io.micrometer.core.instrument.Gauge
                .builder(PREFIX + "evidence.buffered", buffered)
                .description("Audit records waiting to be written")
                .register(registry);
        io.micrometer.core.instrument.Gauge
                .builder(PREFIX + "evidence.dropped", dropped)
                .description("Audit records discarded because the buffer was full")
                .register(registry);
    }

    /**
     * The bounded attribution dimensions.
     *
     * @see RequestIdentity#metricDimensions()
     */
    private Tags dimensionsOf(RequestIdentity identity) {
        List<Tag> tags = identity.metricDimensions().entrySet().stream()
                .map(entry -> Tag.of(entry.getKey(), entry.getValue()))
                .toList();
        return Tags.of(tags);
    }

    /** Whether a decision is one an operator should be alerted about. */
    public static boolean isAlertworthy(Decision decision) {
        return decision == Decision.BLOCK || decision == Decision.REQUIRE_APPROVAL;
    }
}
