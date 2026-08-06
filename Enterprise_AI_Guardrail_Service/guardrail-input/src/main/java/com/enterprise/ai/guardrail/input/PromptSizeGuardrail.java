package com.enterprise.ai.guardrail.input;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Severity;
import com.enterprise.ai.guardrail.common.evidence.Evidence;
import com.enterprise.ai.guardrail.common.policy.CheckSetting;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import com.enterprise.ai.guardrail.common.spi.InputGuardrail;
import java.time.Duration;

/**
 * Enforces the profile's ceiling on prompt size.
 *
 * <h2>Why a size check is a safety control and not just a quota</h2>
 *
 * <p>It looks like cost management, and it does that too, but the security value
 * is larger. Very long prompts are how several attacks work: an injection payload
 * buried at character 90,000 where reviewers and cheaper detectors stop looking; a
 * context-flooding attack that pushes the operator's framing out of the model's
 * effective attention; a bulk-extraction attempt that pastes an entire customer
 * database in and asks for a summary.
 *
 * <p>It also protects <em>this</em> service. Every detector is at least linear in
 * input length and several are worse, so an unbounded prompt is an unbounded
 * guardrail evaluation — an easy way to exhaust the time budget so that a
 * fail-open profile lets the request through unchecked.
 *
 * <p>Which is why this runs first, before anything expensive.
 *
 * <h2>Characters, not tokens</h2>
 *
 * <p>Tokens would be the natural unit and this service cannot use it. Counting
 * tokens means holding a tokenizer per vendor and knowing which model the request
 * is bound for — exactly the vendor knowledge the Model Gateway exists to keep out
 * of every other service. Characters are model-independent, and for a guard rail
 * the approximation is fine: the ratio is stable enough within a language that a
 * ceiling set in characters behaves predictably.
 */
public class PromptSizeGuardrail implements InputGuardrail {

    private static final String ID = "prompt-size";

    /** Option overriding the profile-level {@code maxPromptCharacters} for this check. */
    public static final String OPTION_MAX_CHARACTERS = "maxCharacters";

    /** Option capping the number of retrieved documents. */
    public static final String OPTION_MAX_CONTEXT_DOCUMENTS = "maxContextDocuments";

    @Override
    public String id() {
        return ID;
    }

    @Override
    public GuardrailCheck check() {
        return GuardrailCheck.PROMPT_SIZE;
    }

    @Override
    public int order() {
        // First. It is the cheapest check and it bounds the cost of every other one.
        return 0;
    }

    @Override
    public String description() {
        return "Enforces the profile's ceiling on total prompt size and retrieved document count, "
                + "measured in characters.";
    }

    @Override
    public GuardrailResult evaluate(GuardrailExecutionContext context) {
        long started = System.nanoTime();
        CheckSetting setting = context.settingFor(check());

        int ceiling = (int) setting.numericOption(OPTION_MAX_CHARACTERS)
                .orElse(context.profile().maxPromptCharacters());
        int documentCeiling = (int) setting.numericOption(OPTION_MAX_CONTEXT_DOCUMENTS).orElse(0);

        int actual = context.payload().totalLength();
        int documents = context.contextTexts().size();

        boolean overSize = ceiling > 0 && actual > ceiling;
        boolean overDocuments = documentCeiling > 0 && documents > documentCeiling;

        Duration elapsed = Duration.ofNanos(System.nanoTime() - started);
        if (!overSize && !overDocuments) {
            return GuardrailResult.clean(ID, check(), elapsed);
        }

        GuardrailResult.Builder result = GuardrailResult.builder(ID, check())
                .severity(Severity.MEDIUM)
                // Deterministic: this is arithmetic, not inference. Nothing here is
                // a judgement call, so anything below certainty would be false
                // modesty that a confidence threshold would then act on.
                .confidence(1.0d)
                .duration(elapsed);

        if (overSize) {
            result.evidence(Evidence.builder(ID, check())
                    .ruleId("MAX_CHARACTERS")
                    .severity(Severity.MEDIUM)
                    .confidence(1.0d)
                    // No span: the finding is a property of the whole payload, and
                    // a span covering everything would invite a redactor to delete
                    // the entire prompt.
                    .reason("the prompt is " + actual + " characters, exceeding the "
                            + ceiling + " character ceiling")
                    .retention(context.profile().evidenceRetention())
                    .build());
        }
        if (overDocuments) {
            result.evidence(Evidence.builder(ID, check())
                    .ruleId("MAX_CONTEXT_DOCUMENTS")
                    .severity(Severity.MEDIUM)
                    .confidence(1.0d)
                    .reason("the request carries " + documents + " retrieved documents, exceeding "
                            + "the ceiling of " + documentCeiling)
                    .retention(context.profile().evidenceRetention())
                    .build());
        }

        return result
                .decision(setting.isViolation(Severity.MEDIUM, 1.0d)
                        ? setting.proposedDecision()
                        : Decision.WARN)
                .message("the request exceeds the size limits configured for this use case")
                .build();
    }
}
