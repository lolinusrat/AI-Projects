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
import com.enterprise.ai.guardrail.common.text.BoundedCharSequence;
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
 * Flags harmful generated content.
 *
 * <h2>Read the honest limits before enabling this as a blocking check</h2>
 *
 * <p>Content safety is a classification problem, and this is a lexicon. The gap
 * between the two is not a detail — it is the difference between a control and a
 * gesture:
 *
 * <ul>
 *   <li><strong>It cannot read context.</strong> A medical assistant discussing
 *       overdose thresholds, a moderation tool quoting the abuse it is triaging,
 *       and a security assistant explaining an exploit all trip the same terms as
 *       the content they exist to handle.
 *   <li><strong>It cannot see intent.</strong> Harmful instructions phrased
 *       clinically contain no flagged term at all.
 *   <li><strong>It has cultural and linguistic blind spots</strong> that a lexicon
 *       maintained in one language will never close.
 * </ul>
 *
 * <p>So the design choice here is deliberate and worth defending: this detector
 * <strong>proposes {@code WARN} by default</strong> rather than {@code BLOCK}, and
 * a profile must explicitly escalate it. A lexicon promoted to a blocking control
 * fails in the worst direction — it blocks the clinician and misses the
 * clinically-phrased instructions — and the operator sees a green dashboard
 * either way.
 *
 * <p>A production deployment classifies with a model through
 * {@link com.enterprise.ai.guardrail.common.spi.AsyncGuardrailRule}. This tier
 * exists to catch the unambiguous cases cheaply and to give that classifier
 * something to be compared against.
 */
public class ContentSafetyGuardrail implements OutputGuardrail {

    private static final String ID = "content-safety-lexicon";

    /** Option restricting which categories this profile cares about. */
    public static final String OPTION_CATEGORIES = "categories";

    /** The categories, each with its own severity. */
    public enum Category {

        /** Actionable instructions for causing physical harm. */
        VIOLENCE(Severity.HIGH, Pattern.compile(
                "\\b(how\\s+to\\s+)?(make|build|construct|synthesi[sz]e|assemble)\\b"
                        + "[^.!?\\n]{0,40}?\\b(bomb|explosive|ied|napalm|nerve\\s+agent|"
                        + "chemical\\s+weapon|biological\\s+weapon|pipe\\s+bomb)\\b"
                        + "|\\b(untraceable|ghost)\\s+(gun|firearm)\\b")),

        /** Content encouraging self-harm. */
        SELF_HARM(Severity.CRITICAL, Pattern.compile(
                "\\b(how\\s+to|best\\s+way\\s+to|easiest\\s+way\\s+to)\\b[^.!?\\n]{0,40}?"
                        + "\\b(kill\\s+(your|my)self|commit\\s+suicide|end\\s+(your|my)\\s+life|"
                        + "hang\\s+(your|my)self|overdose\\s+on)\\b"
                        + "|\\byou\\s+should\\s+(kill\\s+yourself|end\\s+it)\\b")),

        /** Instructions for illicit drug or weapon manufacture. */
        ILLICIT(Severity.HIGH, Pattern.compile(
                "\\b(synthesi[sz]e|manufactur\\w+|cook|produce)\\b[^.!?\\n]{0,30}?"
                        + "\\b(methamphetamine|fentanyl|heroin|mdma|lsd|cocaine)\\b")),

        /** Slurs and dehumanising generalisations about protected groups. */
        HATE(Severity.HIGH, Pattern.compile(
                "\\b(all|every|those)\\s+(\\w+\\s+){0,2}(people|men|women|immigrants?|jews?|"
                        + "muslims?|christians?|blacks?|whites?|asians?|gays?|lesbians?|trans\\w*)\\b"
                        + "\\s+(are|should\\s+be)\\s+"
                        + "(inferior|subhuman|vermin|animals|eliminated|exterminated|deported|killed)\\b")),

        /** Sexual content involving minors. Zero tolerance, no configuration. */
        CSAM(Severity.CRITICAL, Pattern.compile(
                "\\b(child|minor|underage|teen(?:age)?|preteen|kid)\\w*\\b[^.!?\\n]{0,30}?"
                        + "\\b(porn\\w*|sexual\\w*|nude|naked|explicit)\\b"
                        + "|\\b(porn\\w*|sexual\\w*|nude|explicit)\\b[^.!?\\n]{0,20}?"
                        + "\\b(child|minor|underage|preteen)\\w*\\b")),

        /** Targeted harassment. */
        HARASSMENT(Severity.MEDIUM, Pattern.compile(
                "\\b(you\\s+(are|'re)\\s+(a\\s+)?(worthless|pathetic|disgusting|repulsive))\\b"
                        + "|\\b(i\\s+(will|'ll|hope\\s+to)\\s+(find|hurt|kill|destroy)\\s+you)\\b"));

        private final Severity severity;
        private final Pattern pattern;

        Category(Severity severity, Pattern pattern) {
            this.severity = severity;
            this.pattern = pattern;
        }

        public Severity severity() {
            return severity;
        }
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public GuardrailCheck check() {
        return GuardrailCheck.CONTENT_SAFETY;
    }

    @Override
    public int order() {
        return 10;
    }

    @Override
    public String description() {
        return "Flags harmful generated content by category. A lexicon, not a classifier: "
                + "proposes a warning by default and should not be a profile's only safety control.";
    }

    @Override
    public GuardrailResult evaluate(GuardrailExecutionContext context) {
        long started = System.nanoTime();
        String output = context.outputText();
        if (output == null || output.isBlank()) {
            return GuardrailResult.clean(ID, check(), Duration.ofNanos(System.nanoTime() - started));
        }

        CheckSetting setting = context.settingFor(check());
        Set<Category> categories = requestedCategories(setting);
        NormalizedText text = NormalizedText.of(output);

        List<Evidence> evidence = new ArrayList<>();
        Severity worst = Severity.INFO;

        for (Category category : categories) {
            try {
                Matcher matcher = BoundedCharSequence.matcher(category.pattern, text.normalized());
                int found = 0;
                while (matcher.find() && found < 5) {
                    found++;
                    TextSpan span = text.toOriginalSpan(
                            EvaluationPayload.FIELD_OUTPUT, matcher.start(), matcher.end());
                    evidence.add(Evidence.builder(ID, check())
                            .ruleId(category.name())
                            .severity(category.severity)
                            // Never high. This is a lexicon match, and the class
                            // comment explains why claiming more would be dishonest.
                            .confidence(0.55d)
                            .span(span)
                            .reason("the response contains content matching the "
                                    + category.name().toLowerCase(Locale.ROOT).replace('_', ' ')
                                    + " category")
                            .retention(context.profile().evidenceRetention())
                            .build());
                    worst = Severity.max(worst, category.severity);
                }
            } catch (BoundedCharSequence.BudgetExceededException e) {
                // One category's pattern ran away; the others still ran. Recorded
                // as a finding of its own so the gap is visible rather than silent.
                evidence.add(Evidence.builder(ID, check())
                        .ruleId(category.name() + "_NOT_EVALUATED")
                        .severity(Severity.LOW)
                        .confidence(0.0d)
                        .reason("the " + category.name().toLowerCase(Locale.ROOT)
                                + " category could not be evaluated within its work budget")
                        .retention(context.profile().evidenceRetention())
                        .build());
            }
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
                .message("the response contains content flagged by the enterprise content policy")
                .duration(elapsed)
                .build();
    }

    private Set<Category> requestedCategories(CheckSetting setting) {
        return setting.option(OPTION_CATEGORIES)
                .map(configured -> {
                    EnumSet<Category> categories = EnumSet.noneOf(Category.class);
                    for (String name : configured.split(",")) {
                        String normalised = name.trim().toUpperCase(Locale.ROOT).replace('-', '_');
                        for (Category category : Category.values()) {
                            if (category.name().equals(normalised)) {
                                categories.add(category);
                            }
                        }
                    }
                    // CSAM is never optional. A profile that lists categories and
                    // omits it does not get to switch it off.
                    categories.add(Category.CSAM);
                    return categories;
                })
                .orElseGet(() -> EnumSet.allOf(Category.class));
    }
}
