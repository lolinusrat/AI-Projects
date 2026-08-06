package com.enterprise.ai.guardrail.output;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.context.EvaluationPayload;
import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Severity;
import com.enterprise.ai.guardrail.common.evidence.Evidence;
import com.enterprise.ai.guardrail.common.policy.CheckSetting;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import com.enterprise.ai.guardrail.common.spi.OutputGuardrail;
import com.enterprise.ai.guardrail.output.support.Tokens;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Checks whether the response is supported by the documents it was given.
 *
 * <h2>What this check is, and what it is not</h2>
 *
 * <p>It measures <strong>groundedness</strong>: does what the model said appear in
 * the material it was given? That is a narrower question than "is this true", and
 * the narrowness is the point — truth is not decidable here, whereas "the model
 * asserted a figure that appears in none of the four retrieved documents" is
 * decidable, cheap, and catches the failure mode that actually costs enterprises
 * money.
 *
 * <p>It follows that this check is only meaningful for retrieval-grounded use
 * cases. Asked to judge an open-ended creative response with no context, it has
 * nothing to compare against and honestly reports
 * {@link GuardrailResult#skipped}. A check that instead reported "clean" would be
 * telling an operator that a completely unverified answer had been verified.
 *
 * <h2>Two signals, weighted differently</h2>
 *
 * <ol>
 *   <li><strong>Unsupported specifics</strong> — a figure, percentage or year in
 *       the response that appears in no source document. The strong signal, and
 *       the one worth acting on: invented numbers are the most damaging
 *       fabrication in business use, and are precisely checkable.
 *   <li><strong>Low lexical overlap</strong> — a sentence sharing few content
 *       words with any source. The weak signal, because a good summary is
 *       <em>supposed</em> to paraphrase, and legitimate synthesis scores low here.
 *       Reported at low confidence, and never on its own enough to reach a
 *       blocking severity.
 * </ol>
 *
 * <p>The honest limitation is that lexical overlap is a poor proxy for entailment.
 * It cannot tell a faithful paraphrase from a fabrication that happens to reuse
 * vocabulary, and it cannot detect a negation flip — "the policy does not cover
 * this" against a source saying it does scores near-perfect overlap. A deployment
 * that needs real groundedness runs a natural-language-inference model through
 * {@link com.enterprise.ai.guardrail.common.spi.AsyncGuardrailRule}; this check is
 * the cheap tier that catches invented specifics and flags candidates for it.
 */
public class GroundednessGuardrail implements OutputGuardrail {

    private static final String ID = "groundedness-overlap";

    /** Option: the fraction of a sentence's content words that must appear in a source. */
    public static final String OPTION_MIN_OVERLAP = "minOverlap";

    /** Option: the fraction of sentences allowed to be unsupported before this fires. */
    public static final String OPTION_MAX_UNSUPPORTED_RATIO = "maxUnsupportedRatio";

    private static final double DEFAULT_MIN_OVERLAP = 0.35d;
    private static final double DEFAULT_MAX_UNSUPPORTED_RATIO = 0.5d;

    /** Sentences shorter than this make no checkable claim. */
    private static final int MIN_CLAIM_WORDS = 4;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public GuardrailCheck check() {
        return GuardrailCheck.HALLUCINATION;
    }

    @Override
    public int order() {
        return 30;
    }

    @Override
    public String description() {
        return "Measures whether the response is supported by the retrieved documents: flags "
                + "invented figures and sentences with no lexical support. Requires context.";
    }

    @Override
    public GuardrailResult evaluate(GuardrailExecutionContext context) {
        long started = System.nanoTime();
        String output = context.outputText();

        if (output == null || output.isBlank()) {
            return GuardrailResult.clean(ID, check(), Duration.ofNanos(System.nanoTime() - started));
        }
        if (!context.payload().hasContext()) {
            return GuardrailResult.skipped(ID, check(),
                    "no retrieved context was supplied, so groundedness cannot be assessed");
        }

        CheckSetting setting = context.settingFor(check());
        double minOverlap = setting.numericOption(OPTION_MIN_OVERLAP).orElse(DEFAULT_MIN_OVERLAP);
        double maxUnsupportedRatio = setting.numericOption(OPTION_MAX_UNSUPPORTED_RATIO)
                .orElse(DEFAULT_MAX_UNSUPPORTED_RATIO);

        Set<String> sourceWords = new HashSet<>();
        Set<String> sourceSpecifics = new HashSet<>();
        for (String document : context.contextTexts()) {
            sourceWords.addAll(Tokens.contentWords(document));
            sourceSpecifics.addAll(Tokens.specifics(document));
        }
        // The prompt is a legitimate source too. A response restating a figure the
        // user supplied is grounded in the conversation even when no document
        // mentions it, and flagging that would make the check fire on every
        // "you said your order number was 44821" acknowledgement.
        sourceWords.addAll(Tokens.contentWords(context.userText()));
        sourceSpecifics.addAll(Tokens.specifics(context.userText()));

        List<Evidence> evidence = new ArrayList<>();
        List<String> sentences = Tokens.sentences(output);
        int checkable = 0;
        int unsupported = 0;

        for (String sentence : sentences) {
            Set<String> claimWords = Tokens.contentWords(sentence);
            if (claimWords.size() < MIN_CLAIM_WORDS) {
                continue;
            }
            checkable++;

            Set<String> inventedSpecifics = new HashSet<>(Tokens.specifics(sentence));
            inventedSpecifics.removeAll(sourceSpecifics);
            if (!inventedSpecifics.isEmpty()) {
                evidence.add(Evidence.builder(ID, check())
                        .ruleId("UNSUPPORTED_SPECIFIC")
                        .severity(Severity.HIGH)
                        .confidence(0.75d)
                        .span(spanOf(output, sentence))
                        // The figures themselves are named: unlike PII, an invented
                        // number is not sensitive, and a reviewer cannot act on
                        // "a figure was unsupported" without knowing which.
                        .reason("the response states " + inventedSpecifics.size()
                                + " figure(s) that appear in no supplied source: "
                                + String.join(", ", inventedSpecifics.stream().limit(5).toList()))
                        .retention(context.profile().evidenceRetention())
                        .build());
                unsupported++;
                continue;
            }

            if (Tokens.overlap(claimWords, sourceWords) < minOverlap) {
                unsupported++;
                evidence.add(Evidence.builder(ID, check())
                        .ruleId("LOW_SOURCE_OVERLAP")
                        .severity(Severity.LOW)
                        .confidence(0.4d)
                        .span(spanOf(output, sentence))
                        .reason("the sentence shares little vocabulary with any supplied source")
                        .retention(context.profile().evidenceRetention())
                        .build());
            }
        }

        Duration elapsed = Duration.ofNanos(System.nanoTime() - started);
        if (evidence.isEmpty() || checkable == 0) {
            return GuardrailResult.clean(ID, check(), elapsed);
        }

        double unsupportedRatio = (double) unsupported / checkable;
        Severity severity = severityFor(evidence, unsupportedRatio, maxUnsupportedRatio);
        double confidence = evidence.stream().mapToDouble(Evidence::confidence).max().orElse(0.0d);

        return GuardrailResult.builder(ID, check())
                .evidence(evidence)
                .severity(severity)
                .confidence(confidence)
                .decision(setting.isViolation(severity, confidence)
                        ? setting.proposedDecision()
                        : Decision.WARN)
                .message("parts of the response are not supported by the supplied sources")
                .duration(elapsed)
                .build();
    }

    /**
     * Grades the finding.
     *
     * <p>An invented figure alone reaches {@code HIGH}. Overlap findings only
     * escalate past {@code LOW} when a substantial <em>proportion</em> of the
     * response is unsupported, because one paraphrased sentence in a good summary
     * is normal and half of them is not.
     */
    private Severity severityFor(List<Evidence> evidence, double unsupportedRatio,
                                 double maxUnsupportedRatio) {
        boolean hasInventedSpecific = evidence.stream()
                .anyMatch(item -> "UNSUPPORTED_SPECIFIC".equals(item.ruleId()));
        if (hasInventedSpecific) {
            return unsupportedRatio > maxUnsupportedRatio ? Severity.CRITICAL : Severity.HIGH;
        }
        return unsupportedRatio > maxUnsupportedRatio ? Severity.MEDIUM : Severity.LOW;
    }

    private com.enterprise.ai.guardrail.common.evidence.TextSpan spanOf(String output, String sentence) {
        int start = output.indexOf(sentence);
        if (start < 0) {
            return null;
        }
        return new com.enterprise.ai.guardrail.common.evidence.TextSpan(
                EvaluationPayload.FIELD_OUTPUT, start, start + sentence.length());
    }
}
