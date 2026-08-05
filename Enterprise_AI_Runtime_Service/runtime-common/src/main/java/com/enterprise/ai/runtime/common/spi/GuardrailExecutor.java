package com.enterprise.ai.runtime.common.spi;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.guardrail.GuardrailDecision;
import reactor.core.publisher.Mono;

/**
 * Executes the guardrail stage against the external guardrail service.
 *
 * <p>The detectors themselves are not here and must not be. Prompt-injection
 * classifiers, PII models and content-policy engines are retrained and
 * re-tuned on their own cadence; embedding them in the request path would mean
 * redeploying the service that serves live traffic every time a detector
 * improves.
 *
 * <p>Returns a decision rather than throwing, because what a violation
 * <em>means</em> depends on the policy's failure mode — the same finding blocks
 * under {@code BLOCK} and merely annotates under {@code ANNOTATE}. Throwing here
 * would hard-code one of those and make the other unreachable.
 */
public interface GuardrailExecutor {

    /**
     * Checks the composed prompt before it costs anything.
     *
     * @param context a request whose prompt has been composed
     */
    Mono<GuardrailDecision> evaluateInput(ExecutionContext context);

    /**
     * Checks generated text before the caller sees it.
     *
     * @param context the request in flight
     * @param output  the generated text
     */
    Mono<GuardrailDecision> evaluateOutput(ExecutionContext context, String output);
}
