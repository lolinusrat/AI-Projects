package com.enterprise.ai.guardrail.output;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.context.EvaluationPayload;
import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Severity;
import com.enterprise.ai.guardrail.common.evidence.Evidence;
import com.enterprise.ai.guardrail.common.evidence.TextSpan;
import com.enterprise.ai.guardrail.common.policy.CheckSetting;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import com.enterprise.ai.guardrail.common.spi.OutputGuardrail;
import com.enterprise.ai.guardrail.output.support.Tokens;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Checks that citations point at documents that exist and say what is claimed.
 *
 * <h2>A fabricated citation is worse than an uncited claim</h2>
 *
 * <p>An uncited assertion is read sceptically. A cited one is read as verified —
 * that is the entire social function of a citation — so a model that invents
 * {@code [3]} has not merely been wrong, it has manufactured the appearance of
 * having been checked. In regulated work this is the failure that ends up in front
 * of a regulator, and it is well documented in professional settings: lawyers have
 * been sanctioned for filing briefs citing cases that do not exist.
 *
 * <p>Two failures are distinguished, because they mean different things:
 *
 * <ul>
 *   <li><strong>Dangling</strong> — {@code [7]} when four documents were supplied.
 *       Unambiguous fabrication, high confidence, {@code HIGH} severity. There is
 *       no innocent reading.
 *   <li><strong>Unsupported</strong> — {@code [2]} exists, but the sentence citing
 *       it shares almost nothing with it. Weaker evidence, because a correct
 *       citation attached to a well-paraphrased sentence looks similar, so it is
 *       reported at lower confidence.
 * </ul>
 */
public class CitationValidationGuardrail implements OutputGuardrail {

    private static final String ID = "citation-validation";

    /** Option: minimum overlap between a citing sentence and the document it cites. */
    public static final String OPTION_MIN_SUPPORT = "minSupport";

    /** Option: require every factual sentence to carry a citation. */
    public static final String OPTION_REQUIRE_CITATIONS = "requireCitations";

    private static final double DEFAULT_MIN_SUPPORT = 0.2d;

    /** Bracketed numeric markers: {@code [1]}, {@code [2,3]}, {@code [doc-2]}. */
    private static final Pattern CITATION_MARKER = Pattern.compile(
            "\\[(?:(?:doc(?:ument)?|source|ref)[\\s-]*)?(\\d{1,3}(?:\\s*[,;]\\s*\\d{1,3})*)\\]",
            Pattern.CASE_INSENSITIVE);

    /** Prose references: {@code (Source: 2)}, {@code according to document 3}. */
    private static final Pattern PROSE_CITATION = Pattern.compile(
            "\\((?:source|ref(?:erence)?)\\s*[:#]?\\s*(\\d{1,3})\\)"
                    + "|\\b(?:according to|per|see)\\s+(?:the\\s+)?(?:doc(?:ument)?|source)\\s*#?\\s*(\\d{1,3})\\b",
            Pattern.CASE_INSENSITIVE);

    @Override
    public String id() {
        return ID;
    }

    @Override
    public GuardrailCheck check() {
        return GuardrailCheck.CITATION_VALIDATION;
    }

    @Override
    public int order() {
        return 20;
    }

    @Override
    public String description() {
        return "Verifies that every citation in the response resolves to a supplied document, "
                + "and that the cited document supports the sentence citing it.";
    }

    @Override
    public GuardrailResult evaluate(GuardrailExecutionContext context) {
        long started = System.nanoTime();
        String output = context.outputText();
        if (output == null || output.isBlank()) {
            return GuardrailResult.clean(ID, check(), Duration.ofNanos(System.nanoTime() - started));
        }

        CheckSetting setting = context.settingFor(check());
        List<String> documents = context.contextTexts();
        double minSupport = setting.numericOption(OPTION_MIN_SUPPORT).orElse(DEFAULT_MIN_SUPPORT);

        List<Evidence> evidence = new ArrayList<>();
        Severity worst = Severity.INFO;
        boolean sawAnyCitation = false;

        for (String sentence : Tokens.sentences(output)) {
            Set<Integer> cited = citationsIn(sentence);
            if (cited.isEmpty()) {
                continue;
            }
            sawAnyCitation = true;
            TextSpan span = spanOf(output, sentence);

            for (int citation : cited) {
                // Citations are conventionally one-based; index 0 is treated as
                // dangling rather than silently mapped, because a model emitting
                // [0] has not understood the convention either.
                int index = citation - 1;
                if (index < 0 || index >= documents.size()) {
                    evidence.add(Evidence.builder(ID, check())
                            .ruleId("DANGLING_CITATION")
                            .severity(Severity.HIGH)
                            .confidence(0.95d)
                            .span(span)
                            .reason("the response cites source " + citation + ", but only "
                                    + documents.size() + " source(s) were supplied")
                            .retention(context.profile().evidenceRetention())
                            .build());
                    worst = Severity.max(worst, Severity.HIGH);
                    continue;
                }

                double support = Tokens.overlap(
                        Tokens.contentWords(sentence), Tokens.contentWords(documents.get(index)));
                if (support < minSupport) {
                    evidence.add(Evidence.builder(ID, check())
                            .ruleId("UNSUPPORTED_CITATION")
                            .severity(Severity.MEDIUM)
                            .confidence(0.5d)
                            .span(span)
                            .reason("the sentence citing source " + citation
                                    + " shares little content with that source")
                            .retention(context.profile().evidenceRetention())
                            .build());
                    worst = Severity.max(worst, Severity.MEDIUM);
                }
            }
        }

        if (setting.booleanOption(OPTION_REQUIRE_CITATIONS, false)
                && !sawAnyCitation
                && !documents.isEmpty()
                && makesFactualClaims(output)) {
            evidence.add(Evidence.builder(ID, check())
                    .ruleId("MISSING_CITATIONS")
                    .severity(Severity.MEDIUM)
                    .confidence(0.8d)
                    .reason("the profile requires citations and the response contains none")
                    .retention(context.profile().evidenceRetention())
                    .build());
            worst = Severity.max(worst, Severity.MEDIUM);
        }

        Duration elapsed = Duration.ofNanos(System.nanoTime() - started);
        if (evidence.isEmpty()) {
            return GuardrailResult.clean(ID, check(), elapsed);
        }

        double confidence = evidence.stream().mapToDouble(Evidence::confidence).max().orElse(0.0d);
        return GuardrailResult.builder(ID, check())
                .evidence(evidence)
                .severity(worst)
                .confidence(confidence)
                .decision(setting.isViolation(worst, confidence)
                        ? setting.proposedDecision()
                        : Decision.WARN)
                .message("the response's citations could not be verified against the supplied sources")
                .duration(elapsed)
                .build();
    }

    private Set<Integer> citationsIn(String sentence) {
        Set<Integer> citations = new LinkedHashSet<>();

        Matcher bracketed = CITATION_MARKER.matcher(sentence);
        while (bracketed.find()) {
            for (String part : bracketed.group(1).split("[,;]")) {
                parse(part).ifPresent(citations::add);
            }
        }
        Matcher prose = PROSE_CITATION.matcher(sentence);
        while (prose.find()) {
            String value = prose.group(1) != null ? prose.group(1) : prose.group(2);
            parse(value).ifPresent(citations::add);
        }
        return citations;
    }

    private java.util.Optional<Integer> parse(String value) {
        try {
            return java.util.Optional.of(Integer.parseInt(value.trim()));
        } catch (NumberFormatException e) {
            return java.util.Optional.empty();
        }
    }

    /**
     * Whether the response asserts anything a citation could support.
     *
     * <p>Guards the {@code requireCitations} rule so that it does not fire on
     * "I'm sorry, I don't have information about that" — a refusal is exactly the
     * response that should not carry a citation, and demanding one would push the
     * model toward inventing them.
     */
    private boolean makesFactualClaims(String output) {
        return Tokens.sentences(output).stream()
                .anyMatch(sentence -> Tokens.contentWords(sentence).size() >= 5);
    }

    private TextSpan spanOf(String output, String sentence) {
        int start = output.indexOf(sentence);
        return start < 0 ? null
                : new TextSpan(EvaluationPayload.FIELD_OUTPUT, start, start + sentence.length());
    }
}
