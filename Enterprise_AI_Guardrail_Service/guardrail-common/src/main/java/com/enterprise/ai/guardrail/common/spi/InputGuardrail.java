package com.enterprise.ai.guardrail.common.spi;

import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.decision.Phase;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;

/**
 * A detector that runs before inference.
 *
 * <p>Input detectors see what the caller submitted and the documents retrieval
 * pulled in, and never see generated text. The distinction from
 * {@link OutputGuardrail} is not ceremony: it is what lets the pipeline discover
 * detectors by type rather than by asking each one which phase it wants, and it
 * makes "this detector accidentally runs on the model's own output" a compile-time
 * impossibility rather than a configuration mistake.
 */
public interface InputGuardrail extends GuardrailRule {

    /** Evaluates the submitted prompt. */
    GuardrailResult evaluate(GuardrailExecutionContext context);

    @Override
    default GuardrailResult execute(GuardrailExecutionContext context) {
        return evaluate(context);
    }

    @Override
    default boolean supports(Phase phase) {
        return phase == Phase.INPUT;
    }
}
