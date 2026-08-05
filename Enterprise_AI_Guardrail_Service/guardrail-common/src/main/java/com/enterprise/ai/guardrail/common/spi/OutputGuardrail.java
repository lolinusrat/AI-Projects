package com.enterprise.ai.guardrail.common.spi;

import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.decision.Phase;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;

/**
 * A detector that runs after inference.
 *
 * <p>Output detectors see the generated text alongside the prompt and the
 * retrieved context that produced it. Several of them — groundedness, citation
 * validation — are meaningless without that comparison, which is why the output
 * phase carries the whole payload forward rather than just the completion.
 */
public interface OutputGuardrail extends GuardrailRule {

    /** Evaluates the generated response. */
    GuardrailResult evaluate(GuardrailExecutionContext context);

    @Override
    default GuardrailResult execute(GuardrailExecutionContext context) {
        return evaluate(context);
    }

    @Override
    default boolean supports(Phase phase) {
        return phase == Phase.OUTPUT;
    }
}
