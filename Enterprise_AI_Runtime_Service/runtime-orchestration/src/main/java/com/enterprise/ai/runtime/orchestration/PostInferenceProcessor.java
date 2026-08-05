package com.enterprise.ai.runtime.orchestration;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.evaluation.EvaluationOutcome;
import com.enterprise.ai.runtime.common.exception.EvaluationException;
import com.enterprise.ai.runtime.common.exception.GuardrailViolationException;
import com.enterprise.ai.runtime.common.guardrail.GuardrailDecision;
import com.enterprise.ai.runtime.common.model.ChatOutcome;
import com.enterprise.ai.runtime.common.policy.GuardrailPolicy;
import com.enterprise.ai.runtime.common.spi.BudgetEnforcer;
import com.enterprise.ai.runtime.common.spi.EvaluationExecutor;
import com.enterprise.ai.runtime.common.spi.GuardrailExecutor;
import com.enterprise.ai.runtime.common.spi.ResponseCache;
import com.enterprise.ai.runtime.common.spi.StageObserver;
import com.enterprise.ai.runtime.common.spi.UsageReporter;
import java.time.Duration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Mono;

/**
 * Everything that happens between the model producing text and the caller
 * receiving it.
 *
 * <p>Ordering here matters as much as in the pre-inference pipeline, and for a
 * blunter reason: each step can only run once the previous one has decided
 * whether there is still a response to talk about.
 *
 * <ol>
 *   <li><strong>Output guardrails</strong> first — they can refuse the response,
 *       and nothing downstream should evaluate, cache or return text that is
 *       about to be withheld.</li>
 *   <li><strong>Evaluation</strong> next, because it can also refuse.</li>
 *   <li><strong>Cache</strong> only after both, so a blocked or failing response
 *       is never stored and served to the next caller.</li>
 *   <li><strong>Budget settlement and usage</strong> last, and unconditionally.
 *       Tokens were spent whatever the verdict, and a response that was generated
 *       and then withheld is the one most worth having in the ledger.</li>
 * </ol>
 */
public class PostInferenceProcessor {

    private static final Logger log = LoggerFactory.getLogger(PostInferenceProcessor.class);

    private static final String STAGE_OUTPUT_GUARDRAILS = "output_guardrails";
    private static final String STAGE_EVALUATION = "evaluation";
    private static final String STAGE_CACHE_STORE = "cache_store";
    private static final String STAGE_USAGE = "usage";

    private final GuardrailExecutor guardrails;
    private final EvaluationExecutor evaluation;
    private final ResponseCache cache;
    private final BudgetEnforcer budget;
    private final UsageReporter usage;
    private final StageObserver observer;

    public PostInferenceProcessor(GuardrailExecutor guardrails, EvaluationExecutor evaluation,
                                  ResponseCache cache, BudgetEnforcer budget, UsageReporter usage,
                                  StageObserver observer) {
        this.guardrails = guardrails;
        this.evaluation = evaluation;
        this.cache = cache;
        this.budget = budget;
        this.usage = usage;
        this.observer = observer == null ? StageObserver.NO_OP : observer;
    }

    /**
     * Runs post-inference processing.
     *
     * @param context the request in flight
     * @param outcome what inference produced
     * @return the outcome to return, possibly redacted or annotated
     */
    public Mono<ChatOutcome> process(ExecutionContext context, ChatOutcome outcome) {
        return applyOutputGuardrails(context, outcome)
                .flatMap(checked -> evaluate(context, checked))
                .flatMap(evaluated -> store(context, evaluated).thenReturn(evaluated))
                .flatMap(finished -> settleAndRecord(context, finished).thenReturn(finished));
    }

    // -------------------------------------------------------------- guardrails

    private Mono<ChatOutcome> applyOutputGuardrails(ExecutionContext context, ChatOutcome outcome) {
        GuardrailPolicy policy = context.requirePolicies().guardrail();
        if (!policy.hasOutputChecks() || outcome.cached()) {
            observer.onStageSkipped(context, STAGE_OUTPUT_GUARDRAILS,
                    outcome.cached() ? "cached" : "not_configured");
            return Mono.just(outcome);
        }

        return timed(context, STAGE_OUTPUT_GUARDRAILS,
                guardrails.evaluateOutput(context, outcome.content())
                        .flatMap(decision -> {
                            context.addFindings(decision.findings());
                            if (!decision.evaluated()) {
                                context.putMetadata("guardrail.output", "not_evaluated");
                                return Mono.just(outcome);
                            }
                            if (!decision.allowed()) {
                                return Mono.error(new GuardrailViolationException(decision));
                            }
                            if (decision.redacted() != null) {
                                context.putMetadata("guardrail.output", "redacted");
                                return Mono.just(outcome.withContent(decision.redacted()));
                            }
                            if (decision.hasFindings()) {
                                context.putMetadata("guardrail.output", "annotated");
                            }
                            return Mono.just(outcome);
                        }));
    }

    // -------------------------------------------------------------- evaluation

    private Mono<ChatOutcome> evaluate(ExecutionContext context, ChatOutcome outcome) {
        return timed(context, STAGE_EVALUATION,
                evaluation.evaluateSynchronously(context, outcome.content())
                        .flatMap(result -> {
                            context.evaluationOutcome(result);

                            // Dispatched but not awaited: asynchronous evaluation
                            // must not add its latency to the caller's request.
                            evaluation.evaluateAsynchronously(context, outcome.content()).subscribe();

                            if (result.blocking() && !result.passed()) {
                                return Mono.error(EvaluationException.blocked(result));
                            }
                            return Mono.just(annotate(outcome, result));
                        }));
    }

    private ChatOutcome annotate(ChatOutcome outcome, EvaluationOutcome result) {
        return result.score() == null ? outcome : outcome.withEvaluationScore(result.score());
    }

    // ------------------------------------------------------------------- cache

    private Mono<Void> store(ExecutionContext context, ChatOutcome outcome) {
        if (outcome.cached()) {
            return Mono.empty();
        }
        return timed(context, STAGE_CACHE_STORE, cache.store(context, outcome).then(Mono.just(true)))
                .then()
                .onErrorResume(failure -> {
                    log.warn("could not cache the response for request {}: {}",
                            context.requestId(), failure.toString());
                    return Mono.empty();
                });
    }

    // ------------------------------------------------------ settlement & usage

    /**
     * Settles the budget and writes the ledger row.
     *
     * <p>Neither can fail the request. The caller has their answer, and both of
     * these are bookkeeping about an event that has already happened.
     */
    private Mono<Void> settleAndRecord(ExecutionContext context, ChatOutcome outcome) {
        return budget.settle(context, context.tokenUsage(), context.cost())
                .then(timed(context, STAGE_USAGE,
                        usage.record(context, outcome).then(Mono.just(true))).then())
                .onErrorResume(failure -> {
                    log.error("post-inference accounting failed for request {}: {}",
                            context.requestId(), failure.toString());
                    return Mono.empty();
                });
    }

    /**
     * Records a failure against the ledger.
     *
     * <p>Called by the orchestrator for every failure path, so that a request
     * refused by a guardrail or a budget still appears in usage. Failures are the
     * rows most worth having: nobody investigates why the successes succeeded.
     */
    public Mono<Void> recordFailure(ExecutionContext context, String errorType, Throwable failure) {
        return usage.recordFailure(context, errorType, failure)
                .onErrorResume(problem -> Mono.empty());
    }

    /** Times and observes one post-inference step, mirroring what the pipeline does for stages. */
    private <T> Mono<T> timed(ExecutionContext context, String stage, Mono<T> action) {
        return Mono.defer(() -> {
            long startedAt = System.nanoTime();
            Object token = observer.onStageStarted(context, stage);
            return action
                    .doOnSuccess(ignored -> {
                        Duration elapsed = Duration.ofNanos(System.nanoTime() - startedAt);
                        context.recordTiming(stage, elapsed);
                        observer.onStageCompleted(context, stage, elapsed, token);
                    })
                    .doOnError(failure -> {
                        Duration elapsed = Duration.ofNanos(System.nanoTime() - startedAt);
                        context.recordTiming(stage, elapsed);
                        observer.onStageFailed(context, stage, elapsed, failure, token);
                    });
        });
    }

    /** Exposed so the streaming path can reuse the same guardrail semantics. */
    GuardrailDecision.Phase outputPhase() {
        return GuardrailDecision.Phase.OUTPUT;
    }
}
