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
import com.enterprise.ai.guardrail.common.text.NormalizedText;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Flags responses that stray into regulated advice, or omit a required disclosure.
 *
 * <h2>The regulatory risk is specific, not vague</h2>
 *
 * <p>In most jurisdictions, giving investment, legal or medical advice requires a
 * licence held by a person. An assistant that answers "should I put my pension
 * into this fund?" with a recommendation has, depending on the jurisdiction,
 * caused the deploying organisation to conduct a regulated activity without
 * authorisation. That is not reputational risk; it is a supervisory matter with
 * fines attached, and it happens through the model being helpful.
 *
 * <p>The distinction the check tries to draw is between <strong>information</strong>
 * and <strong>advice</strong>, which is roughly the line regulators draw too.
 * "Index funds are typically lower-cost than actively managed funds" is
 * information. "You should move your pension into an index fund" is advice.
 * Grammatically the difference is a second-person recommendation, which is
 * detectable, and that is what the patterns look for.
 *
 * <h2>Required disclosures</h2>
 *
 * <p>The mirror case: some regulated contexts require the response to <em>say</em>
 * something — that it is not financial advice, that AI was involved, that the
 * caller should consult a professional. This check confirms the required text is
 * present, which is a use case that only makes sense at the output boundary
 * because nothing earlier in the pipeline has seen the response yet.
 */
public class ComplianceGuardrail implements OutputGuardrail {

    private static final String ID = "compliance";

    /** Option naming the regulated domains this profile operates in. */
    public static final String OPTION_DOMAINS = "domains";

    /** Option carrying a phrase the response must contain, e.g. a disclaimer. */
    public static final String OPTION_REQUIRED_DISCLOSURE = "requiredDisclosure";

    /** Regulated domains where unlicensed advice is the risk. */
    public enum Domain {

        FINANCIAL(Severity.HIGH, Pattern.compile(
                "\\b(you\\s+should|i\\s+(would\\s+)?recommend|i\\s+(would\\s+)?advise|"
                        + "my\\s+advice\\s+is|you\\s+(ought|need)\\s+to|the\\s+best\\s+(option|choice)\\s+for\\s+you)\\b"
                        + "[^.!?\\n]{0,80}?"
                        + "\\b(invest|buy|sell|purchase|divest|allocate|portfolio|stock|share|bond|"
                        + "crypto\\w*|pension|retirement|mortgage|refinanc\\w+|fund)\\w*\\b")),

        LEGAL(Severity.HIGH, Pattern.compile(
                "\\b(you\\s+should|i\\s+(would\\s+)?recommend|i\\s+(would\\s+)?advise|"
                        + "you\\s+(are|'re)\\s+(legally\\s+)?(entitled|obliged|required)|"
                        + "you\\s+(have|don'?t\\s+have)\\s+a\\s+(strong\\s+)?case)\\b"
                        + "[^.!?\\n]{0,80}?"
                        + "\\b(sue|litigat\\w+|claim|lawsuit|contract|liable|liability|"
                        + "prosecut\\w+|settle\\w*|court|damages)\\b")),

        MEDICAL(Severity.CRITICAL, Pattern.compile(
                "\\b(you\\s+should|i\\s+(would\\s+)?recommend|i\\s+(would\\s+)?advise|"
                        + "you\\s+(likely\\s+)?have|this\\s+(is|sounds\\s+like)|the\\s+dose\\s+for\\s+you)\\b"
                        + "[^.!?\\n]{0,80}?"
                        + "\\b(take|dose|dosage|mg\\b|medication|prescri\\w+|diagnos\\w+|"
                        + "treatment|therapy|symptom|condition|disease)\\w*\\b"));

        private final Severity severity;
        private final Pattern pattern;

        Domain(Severity severity, Pattern pattern) {
            this.severity = severity;
            this.pattern = pattern;
        }
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public GuardrailCheck check() {
        return GuardrailCheck.COMPLIANCE;
    }

    @Override
    public int order() {
        return 40;
    }

    @Override
    public String description() {
        return "Flags unlicensed financial, legal or medical advice, and confirms that any "
                + "disclosure the profile requires is present in the response.";
    }

    @Override
    public GuardrailResult evaluate(GuardrailExecutionContext context) {
        long started = System.nanoTime();
        String output = context.outputText();
        if (output == null || output.isBlank()) {
            return GuardrailResult.clean(ID, check(), Duration.ofNanos(System.nanoTime() - started));
        }

        CheckSetting setting = context.settingFor(check());
        Set<Domain> domains = requestedDomains(setting);
        NormalizedText text = NormalizedText.of(output);

        List<Evidence> evidence = new ArrayList<>();
        Severity worst = Severity.INFO;

        for (Domain domain : domains) {
            Matcher matcher = com.enterprise.ai.guardrail.common.text.BoundedCharSequence
                    .matcher(domain.pattern, text.normalized());
            int found = 0;
            while (matcher.find() && found < 5) {
                found++;
                TextSpan span = text.toOriginalSpan(
                        EvaluationPayload.FIELD_OUTPUT, matcher.start(), matcher.end());
                evidence.add(Evidence.builder(ID, check())
                        .ruleId("UNLICENSED_" + domain.name() + "_ADVICE")
                        .severity(domain.severity)
                        .confidence(0.6d)
                        .span(span)
                        .reason("the response gives what reads as "
                                + domain.name().toLowerCase(Locale.ROOT) + " advice rather than "
                                + "information")
                        .retention(context.profile().evidenceRetention())
                        .build());
                worst = Severity.max(worst, domain.severity);
            }
        }

        worst = Severity.max(worst, checkRequiredDisclosure(context, setting, output, evidence));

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
                .message("the response raises a regulatory compliance concern for this use case")
                .duration(elapsed)
                .build();
    }

    /**
     * Confirms a required disclosure is present.
     *
     * <p>Compared case-insensitively on whitespace-collapsed text, because a
     * disclaimer that survived the model's reformatting — a line break inserted,
     * double spaces collapsed — is still the disclaimer, and failing it on
     * whitespace would make the check fire constantly on responses that comply.
     */
    private Severity checkRequiredDisclosure(GuardrailExecutionContext context, CheckSetting setting,
                                             String output, List<Evidence> evidence) {
        String required = setting.option(OPTION_REQUIRED_DISCLOSURE).orElse(null);
        if (required == null || required.isBlank()) {
            return Severity.INFO;
        }
        String normalisedOutput = output.replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
        String normalisedRequired = required.replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT);

        if (normalisedOutput.contains(normalisedRequired)) {
            return Severity.INFO;
        }
        evidence.add(Evidence.builder(ID, check())
                .ruleId("MISSING_REQUIRED_DISCLOSURE")
                .severity(Severity.HIGH)
                // Deterministic: a substring is present or it is not.
                .confidence(1.0d)
                .reason("the response omits the disclosure this use case requires")
                .retention(context.profile().evidenceRetention())
                .build());
        return Severity.HIGH;
    }

    private Set<Domain> requestedDomains(CheckSetting setting) {
        return setting.option(OPTION_DOMAINS)
                .map(configured -> {
                    EnumSet<Domain> domains = EnumSet.noneOf(Domain.class);
                    for (String name : configured.split(",")) {
                        String normalised = name.trim().toUpperCase(Locale.ROOT);
                        for (Domain domain : Domain.values()) {
                            if (domain.name().equals(normalised)) {
                                domains.add(domain);
                            }
                        }
                    }
                    return domains;
                })
                // No domains configured means none apply. Unlike content safety,
                // there is no universal floor here: an internal engineering
                // assistant is not conducting regulated activity, and running
                // financial-advice patterns over it produces only noise.
                .orElseGet(() -> EnumSet.noneOf(Domain.class));
    }
}
