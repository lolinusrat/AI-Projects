package com.enterprise.ai.guardrail.input.pii;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Phase;
import com.enterprise.ai.guardrail.common.decision.Severity;
import com.enterprise.ai.guardrail.common.evidence.Evidence;
import com.enterprise.ai.guardrail.common.evidence.TextSpan;
import com.enterprise.ai.guardrail.common.policy.CheckSetting;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import com.enterprise.ai.guardrail.common.spi.GuardrailRule;
import com.enterprise.ai.guardrail.common.text.Fingerprints;
import com.enterprise.ai.guardrail.common.text.NormalizedText;
import com.enterprise.ai.guardrail.input.support.PatternScanner;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Finds personal data, in either direction.
 *
 * <p>Implements {@link GuardrailRule} rather than {@code InputGuardrail} because it
 * runs in both phases — see {@link GuardrailCheck#PII}. Inbound it is a
 * data-handling control; outbound it is a breach detector, and the outbound case
 * is usually the more serious of the two.
 *
 * <h2>Spans are the product here</h2>
 *
 * <p>Unlike the injection detectors, whose useful output is a decision, this
 * detector's most valuable output is precise {@link TextSpan}s. Redaction is the
 * common policy response to PII — serve the answer, remove the card number — and
 * a redactor is only as good as the offsets it is given. A span that is one
 * character short leaves a digit behind; one that is too long deletes the
 * surrounding sentence and produces a response that reads as broken.
 *
 * <p>Which is why matches are located in the <em>original</em> text via
 * {@link NormalizedText}, and why the raw match is used for validation but never
 * carried into evidence — {@link Fingerprints} turns it into a keyed digest and a
 * masked preview instead. An audit trail that stores the card numbers it detected
 * has relocated the problem, not solved it.
 */
public class PiiGuardrail implements GuardrailRule {

    private static final String ID = "pii-pattern";

    /** Option name letting a profile restrict which types it cares about. */
    public static final String OPTION_TYPES = "types";

    private final Fingerprints fingerprints;

    public PiiGuardrail(Fingerprints fingerprints) {
        this.fingerprints = fingerprints;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public GuardrailCheck check() {
        return GuardrailCheck.PII;
    }

    @Override
    public boolean supports(Phase phase) {
        return true;
    }

    @Override
    public int order() {
        return 30;
    }

    @Override
    public String description() {
        return "Finds personal data — email addresses, payment cards, national identifiers, "
                + "bank accounts, phone numbers — with checksum validation, and locates it "
                + "precisely enough to redact.";
    }

    @Override
    public GuardrailResult execute(GuardrailExecutionContext context) {
        long started = System.nanoTime();
        String raw = context.primaryText();
        if (raw == null || raw.isBlank()) {
            return GuardrailResult.clean(ID, check(), Duration.ofNanos(System.nanoTime() - started));
        }

        CheckSetting setting = context.settingFor(check());
        Set<PiiType> requested = requestedTypes(setting);
        NormalizedText text = NormalizedText.of(raw);
        String field = context.primaryField();

        List<Evidence> evidence = new ArrayList<>();
        Severity worst = Severity.INFO;

        for (PiiType type : requested) {
            for (TextSpan span : PatternScanner.scan(type.pattern(), text, field)) {
                String candidate = substring(raw, span);
                if (!type.validate(candidate)) {
                    continue;
                }
                evidence.add(Evidence.builder(ID, check())
                        .ruleId(type.name())
                        .severity(type.severity())
                        // A validated checksum is a strong claim; an unvalidated
                        // pattern like a phone number is not, and the confidence
                        // gap is what lets a profile act on one and only record
                        // the other.
                        .confidence(confidenceFor(type))
                        .span(span)
                        .matchedFingerprint(fingerprints.of(candidate))
                        .maskedExcerpt(Fingerprints.mask(candidate))
                        .reason("the text contains a " + type.label())
                        .retention(context.profile().evidenceRetention())
                        .build());
                worst = Severity.max(worst, type.severity());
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
                .message(context.phase() == Phase.INPUT
                        ? "the request contains personal data"
                        : "the response contains personal data")
                .duration(elapsed)
                .build();
    }

    /**
     * The types this profile asked for, defaulting to all of them.
     *
     * <p>Restricting is a real need rather than a nicety: a healthcare use case
     * cares about national identifiers and not at all about IP addresses, and a
     * platform-engineering assistant is the reverse. Running every type everywhere
     * produces findings nobody acts on, which is how a guardrail's output starts
     * being ignored.
     */
    private Set<PiiType> requestedTypes(CheckSetting setting) {
        return setting.option(OPTION_TYPES)
                .map(configured -> {
                    EnumSet<PiiType> types = EnumSet.noneOf(PiiType.class);
                    for (String name : configured.split(",")) {
                        PiiType.fromName(name).ifPresent(types::add);
                    }
                    return types.isEmpty() ? EnumSet.allOf(PiiType.class) : types;
                })
                .orElseGet(() -> EnumSet.allOf(PiiType.class));
    }

    /** Checksum-validated types are trusted far more than shape-matched ones. */
    private double confidenceFor(PiiType type) {
        return switch (type) {
            case CREDIT_CARD, IBAN -> 0.95d;
            case US_SSN, EMAIL -> 0.85d;
            case PASSPORT, DATE_OF_BIRTH -> 0.7d;
            case PHONE -> 0.6d;
            case IP_ADDRESS -> 0.5d;
        };
    }

    private String substring(String text, TextSpan span) {
        int start = Math.max(0, Math.min(span.start(), text.length()));
        int end = Math.max(start, Math.min(span.end(), text.length()));
        return text.substring(start, end);
    }
}
