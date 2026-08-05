package com.enterprise.ai.runtime.common.spi;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.evaluation.EvaluationOutcome;
import reactor.core.publisher.Mono;

/**
 * Measures a response according to the evaluation policy.
 *
 * <p>Two methods, because the two modes have opposite constraints.
 * {@link #evaluateSynchronously} is on the critical path and may refuse a
 * response, so it must be cheap and deterministic. {@link #evaluateAsynchronously}
 * runs after the caller has their answer and may be as expensive as it likes,
 * including a second model call.
 *
 * <p>Collapsing them into one method is how evaluation ends up either useless
 * (never blocking anything) or intolerable (doubling latency on every request).
 */
public interface EvaluationExecutor {

    /**
     * Runs the checks that may block the response.
     *
     * @param context the request in flight
     * @param output  the generated text
     * @return the outcome; {@link EvaluationOutcome#NOT_EVALUATED} when policy
     *         configures no synchronous checks
     */
    Mono<EvaluationOutcome> evaluateSynchronously(ExecutionContext context, String output);

    /**
     * Schedules the checks that run after the response is returned.
     *
     * <p>Returns immediately. The work is dispatched, not awaited: awaiting it
     * would make it synchronous evaluation with extra steps.
     *
     * @param context the request in flight
     * @param output  the generated text
     */
    Mono<Void> evaluateAsynchronously(ExecutionContext context, String output);
}
