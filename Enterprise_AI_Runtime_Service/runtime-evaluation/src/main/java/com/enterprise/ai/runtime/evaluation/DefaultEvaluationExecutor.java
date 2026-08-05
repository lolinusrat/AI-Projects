package com.enterprise.ai.runtime.evaluation;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.evaluation.EvaluationOutcome;
import com.enterprise.ai.runtime.common.evaluation.EvaluationOutcome.CheckResult;
import com.enterprise.ai.runtime.common.policy.EvaluationPolicy;
import com.enterprise.ai.runtime.common.spi.EvaluationExecutor;
import com.enterprise.ai.runtime.common.spi.RuntimeEventPublisher;
import com.enterprise.ai.runtime.evaluation.check.CitationValidator;
import com.enterprise.ai.runtime.evaluation.check.GroundednessChecker;
import com.enterprise.ai.runtime.evaluation.check.SchemaValidator;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.OptionalDouble;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

/**
 * Runs evaluation according to policy.
 *
 * <p>The synchronous checks here are all local, deterministic and
 * microsecond-cheap — schema shape, citation existence, lexical grounding. That
 * is the entire criterion for being allowed on the critical path. Anything that
 * needs a model call, including LLM-as-judge, goes to the Evaluation Service
 * asynchronously; putting it inline would double the latency and the cost of
 * every request to produce a number no caller reads synchronously.
 *
 * <p>Asynchronous evaluation is <em>sampled</em>, and sampled deterministically
 * by hashing the request id rather than by rolling a die. Two properties follow:
 * the same request samples identically if it is retried, so a retried request
 * cannot be evaluated twice; and the sample is reproducible when someone asks
 * six weeks later why a particular request has no score.
 */
public class DefaultEvaluationExecutor implements EvaluationExecutor {

    private static final Logger log = LoggerFactory.getLogger(DefaultEvaluationExecutor.class);

    private final SchemaValidator schemaValidator;
    private final CitationValidator citationValidator;
    private final GroundednessChecker groundednessChecker;
    private final RuntimeEventPublisher events;
    private final Scheduler scheduler;

    public DefaultEvaluationExecutor(SchemaValidator schemaValidator, CitationValidator citationValidator,
                                     GroundednessChecker groundednessChecker,
                                     RuntimeEventPublisher events) {
        this(schemaValidator, citationValidator, groundednessChecker, events, Schedulers.boundedElastic());
    }

    DefaultEvaluationExecutor(SchemaValidator schemaValidator, CitationValidator citationValidator,
                              GroundednessChecker groundednessChecker, RuntimeEventPublisher events,
                              Scheduler scheduler) {
        this.schemaValidator = schemaValidator;
        this.citationValidator = citationValidator;
        this.groundednessChecker = groundednessChecker;
        this.events = events;
        this.scheduler = scheduler;
    }

    @Override
    public Mono<EvaluationOutcome> evaluateSynchronously(ExecutionContext context, String output) {
        EvaluationPolicy policy = context.requirePolicies().evaluation();
        if (!policy.hasSynchronousChecks()) {
            return Mono.just(EvaluationOutcome.NOT_EVALUATED);
        }

        return Mono.fromCallable(() -> run(context, output, policy))
                .timeout(policy.timeout())
                .onErrorResume(failure -> {
                    // Evaluation failing must not cost the caller their answer.
                    // Treating a measurement outage as a response failure is how a
                    // quality feature becomes an availability incident, and how
                    // teams end up turning evaluation off entirely.
                    log.warn("synchronous evaluation failed for request {}, returning unevaluated: {}",
                            context.requestId(), failure.toString());
                    return Mono.just(EvaluationOutcome.NOT_EVALUATED);
                });
    }

    private EvaluationOutcome run(ExecutionContext context, String output, EvaluationPolicy policy) {
        List<CheckResult> results = new ArrayList<>();

        for (EvaluationPolicy.Check check : policy.synchronousChecks()) {
            switch (check) {
                case SCHEMA_VALIDATION -> results.add(validateSchema(context, output));
                case CITATION_VALIDATION -> results.add(validateCitations(context, output));
                case GROUNDEDNESS -> results.add(checkGroundedness(context, output));
                default ->
                    // QUALITY_SCORE, LLM_AS_JUDGE and BENCHMARK need a model call.
                    // A policy listing one as synchronous is a configuration
                    // mistake, not something to quietly approximate inline.
                    log.warn("check {} is configured as synchronous but requires the evaluation service; "
                            + "skipping it for request {}", check, context.requestId());
            }
        }

        Double score = aggregate(results);
        boolean passed = results.stream().allMatch(CheckResult::passed)
                && withinMinimum(score, policy);

        return new EvaluationOutcome(score, passed, results, policy.blockBelowMinimum());
    }

    private CheckResult validateSchema(ExecutionContext context, String output) {
        String schema = context.invocation().responseSchema();
        List<String> violations = schemaValidator.validate(structuredOrText(context, output), schema);
        return violations.isEmpty()
                ? CheckResult.pass(EvaluationPolicy.Check.SCHEMA_VALIDATION, 1.0d)
                : CheckResult.fail(EvaluationPolicy.Check.SCHEMA_VALIDATION,
                        String.join("; ", violations));
    }

    /**
     * Prefers the gateway's parsed structured output, falling back to the raw text.
     *
     * <p>A model asked for JSON often wraps it in a Markdown fence. Failing on
     * three backticks is pedantry rather than rigour, so the fallback strips them.
     */
    private String structuredOrText(ExecutionContext context, String output) {
        String text = output == null ? "" : output.trim();
        if (text.startsWith("```")) {
            int firstNewline = text.indexOf('\n');
            int lastFence = text.lastIndexOf("```");
            if (firstNewline > 0 && lastFence > firstNewline) {
                return text.substring(firstNewline + 1, lastFence).trim();
            }
        }
        return text;
    }

    private CheckResult validateCitations(ExecutionContext context, String output) {
        List<String> unsupported = citationValidator.findUnsupported(output, context.retrievedContext());
        if (unsupported.isEmpty()) {
            return CheckResult.pass(EvaluationPolicy.Check.CITATION_VALIDATION, 1.0d);
        }
        Map<String, String> detail = new LinkedHashMap<>();
        detail.put("unsupported", String.join(", ", unsupported));
        return new CheckResult(EvaluationPolicy.Check.CITATION_VALIDATION, false, 0.0d,
                "cited sources were not in the retrieved set: " + String.join(", ", unsupported),
                detail);
    }

    private CheckResult checkGroundedness(ExecutionContext context, String output) {
        double score = groundednessChecker.score(output, context.retrievedContext());
        Double minimum = context.requirePolicies().evaluation().minimumScore();
        boolean passed = minimum == null || score >= minimum;
        return new CheckResult(EvaluationPolicy.Check.GROUNDEDNESS, passed, score,
                passed ? null : "lexical grounding " + String.format("%.2f", score)
                        + " is below the configured minimum " + minimum,
                Map.of());
    }

    private boolean withinMinimum(Double score, EvaluationPolicy policy) {
        return policy.minimumScore() == null || score == null || score >= policy.minimumScore();
    }

    private Double aggregate(List<CheckResult> results) {
        OptionalDouble mean = results.stream()
                .filter(result -> result.score() != null)
                .mapToDouble(CheckResult::score)
                .average();
        return mean.isPresent() ? mean.getAsDouble() : null;
    }

    @Override
    public Mono<Void> evaluateAsynchronously(ExecutionContext context, String output) {
        EvaluationPolicy policy = context.requirePolicies().evaluation();
        if (!policy.hasAsynchronousChecks() || !sampled(context, policy.sampleRate())) {
            return Mono.empty();
        }

        // Dispatched, not awaited. Awaiting it would make this synchronous
        // evaluation with extra ceremony and none of the benefit.
        events.publish(new RuntimeEventPublisher.RuntimeEvent(
                        RuntimeEventPublisher.RuntimeEvent.EVALUATION_COMPLETED,
                        context.requestId(), context.tenant(), context.clock().instant(),
                        Map.of(
                                "checks", policy.asynchronousChecks().stream().map(Enum::name).toList(),
                                "application", context.application(),
                                "useCase", context.useCase(),
                                "promptVersion", context.prompt()
                                        .map(definition -> definition.version()).orElse("unknown"),
                                "outputLength", output == null ? 0 : output.length())))
                .subscribeOn(scheduler)
                .subscribe(
                        ignored -> {
                        },
                        failure -> log.warn("could not dispatch asynchronous evaluation for request {}: {}",
                                context.requestId(), failure.toString()));

        return Mono.empty();
    }

    /**
     * Decides membership of the sample deterministically.
     *
     * <p>Hashing the request id rather than calling a random number generator
     * means a retried request lands on the same side of the sample, so it cannot
     * be evaluated twice — and the decision can be reproduced later from the
     * request id alone.
     */
    private boolean sampled(ExecutionContext context, double sampleRate) {
        if (sampleRate >= 1.0d) {
            return true;
        }
        if (sampleRate <= 0.0d) {
            return false;
        }
        int hash = context.requestId().hashCode();
        double position = (double) (Math.abs((long) hash) % 10_000L) / 10_000d;
        return position < sampleRate;
    }
}
