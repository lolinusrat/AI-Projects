package com.enterprise.ai.guardrail.common.spi;

import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import reactor.core.publisher.Mono;

/**
 * A detector whose work is genuinely asynchronous.
 *
 * <p>The interesting detectors eventually stop being regular expressions. A
 * transformer-based injection classifier, a toxicity model, an entailment model
 * scoring groundedness — those live behind a network call to a model-serving
 * endpoint, and they are the ones a serious deployment actually relies on.
 *
 * <p>They must not be written as {@link GuardrailRule} implementations that block
 * on a client. This service runs on WebFlux with a small event-loop pool sized to
 * cores; one detector blocking for 80ms on an inference call does not cost 80ms,
 * it costs the throughput of an entire event-loop thread for 80ms, and at any
 * real request rate the pool is exhausted and every unrelated request queues
 * behind it. Implementing this interface instead keeps the call non-blocking and
 * lets the pipeline compose it with a timeout.
 *
 * <p>The pipeline treats both kinds uniformly by lifting synchronous rules onto a
 * bounded-elastic scheduler; implementing this directly avoids that hop.
 *
 * <p>The {@link #execute} inherited from {@link GuardrailRule} is unavailable and
 * throws, which is deliberate: there is no correct synchronous implementation of
 * an asynchronous detector, and offering one that blocks would recreate exactly
 * the problem this interface exists to prevent.
 */
public interface AsyncGuardrailRule extends GuardrailRule {

    /** Runs the detector without blocking. Errors belong in the {@code Mono}, not thrown. */
    Mono<GuardrailResult> evaluateAsync(GuardrailExecutionContext context);

    @Override
    default GuardrailResult execute(GuardrailExecutionContext context) {
        throw new UnsupportedOperationException(
                "asynchronous detector " + id() + " must be executed through evaluateAsync; "
                        + "blocking on it would starve the event loop");
    }
}
