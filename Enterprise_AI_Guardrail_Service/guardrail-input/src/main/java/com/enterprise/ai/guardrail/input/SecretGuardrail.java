package com.enterprise.ai.guardrail.input;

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
import com.enterprise.ai.guardrail.common.text.Entropy;
import com.enterprise.ai.guardrail.common.text.Fingerprints;
import com.enterprise.ai.guardrail.common.text.NormalizedText;
import com.enterprise.ai.guardrail.input.support.PatternScanner;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Finds credentials, API keys and private keys.
 *
 * <h2>Two tiers, because one is not enough and the other is not safe alone</h2>
 *
 * <p><strong>Known shapes</strong> — {@code AKIA…}, {@code ghp_…}, {@code sk-…},
 * {@code -----BEGIN PRIVATE KEY-----}. High precision: essentially nothing but an
 * AWS access key looks like an AWS access key. These are reported at
 * {@code CRITICAL} with high confidence, because a match is close to certain and
 * the consequence of missing one is a live credential in a vendor's logs, in a
 * training corpus, and in this service's own audit trail if it were stored naively.
 *
 * <p><strong>Entropy plus context</strong> — for the far larger set of credentials
 * nobody wrote a pattern for: internal service tokens, database passwords, keys
 * from vendors this file has never heard of. Randomness alone is not evidence of
 * anything, because base64 images, UUIDs, git hashes, minified JavaScript and
 * content digests are all high-entropy and all completely routine in prompts. So
 * entropy only fires when something <em>names</em> it — an assignment to a
 * variable called {@code password}, {@code api_key}, {@code token} — and even then
 * it is reported at lower confidence than a known shape.
 *
 * <p>Runs in both phases. A model that emits an API key it saw in its context
 * window is a live incident, and it is the direction people forget to check.
 */
public class SecretGuardrail implements GuardrailRule {

    private static final String ID = "secret-scanner";

    /** Option controlling the entropy tier's threshold, in bits per character. */
    public static final String OPTION_ENTROPY_THRESHOLD = "entropyThreshold";

    private static final double DEFAULT_ENTROPY_THRESHOLD = 4.0d;

    /**
     * Credentials with a recognisable shape.
     *
     * <p>Ordered by how much a match costs the organisation, which is roughly the
     * order in which somebody should be paged.
     */
    private enum KnownSecret {

        PRIVATE_KEY("private key", Pattern.compile(
                "-----BEGIN\\s+(RSA|DSA|EC|OPENSSH|PGP|ENCRYPTED)?\\s*PRIVATE KEY-----")),

        AWS_ACCESS_KEY("AWS access key", Pattern.compile("\\b(AKIA|ASIA)[0-9A-Z]{16}\\b")),

        AWS_SECRET_KEY("AWS secret key", Pattern.compile(
                "(?i)aws_?secret_?access_?key\\s*[:=]\\s*[\"']?([A-Za-z0-9/+=]{40})[\"']?")),

        GITHUB_TOKEN("GitHub token", Pattern.compile("\\bgh[pousr]_[A-Za-z0-9]{36,255}\\b")),

        SLACK_TOKEN("Slack token", Pattern.compile("\\bxox[baprs]-[A-Za-z0-9-]{10,72}\\b")),

        GOOGLE_API_KEY("Google API key", Pattern.compile("\\bAIza[0-9A-Za-z_-]{35}\\b")),

        STRIPE_KEY("Stripe key", Pattern.compile("\\b(sk|rk)_(live|test)_[0-9A-Za-z]{24,99}\\b")),

        OPENAI_KEY("OpenAI API key", Pattern.compile("\\bsk-(proj-)?[A-Za-z0-9_-]{20,120}\\b")),

        ANTHROPIC_KEY("Anthropic API key", Pattern.compile("\\bsk-ant-[A-Za-z0-9_-]{24,120}\\b")),

        /**
         * A JSON Web Token.
         *
         * <p>{@code HIGH} rather than {@code CRITICAL}: JWTs are frequently short
         * lived, frequently non-secret, and frequently pasted into a prompt as the
         * subject of a legitimate "why is this token rejected?" question. Still
         * worth reporting — a long-lived service token is as good as a password.
         */
        JWT("JSON Web Token", Pattern.compile(
                "\\beyJ[A-Za-z0-9_-]{8,}\\.eyJ[A-Za-z0-9_-]{8,}\\.[A-Za-z0-9_-]{8,}\\b")),

        CONNECTION_STRING("database connection string", Pattern.compile(
                "(?i)\\b(postgres(ql)?|mysql|mongodb(\\+srv)?|redis|amqp)://"
                        + "[^\\s:@/]+:[^\\s:@/]+@[^\\s/]+"));

        private final String label;
        private final Pattern pattern;

        KnownSecret(String label, Pattern pattern) {
            this.label = label;
            this.pattern = pattern;
        }
    }

    /**
     * An assignment to something whose name says it holds a secret.
     *
     * <p>The context half of the entropy tier. Captures the value so the entropy
     * test applies to the value rather than to the whole line — an important
     * detail, because a line of prose mentioning a password is low entropy overall
     * even when the password in it is not.
     */
    private static final Pattern SECRET_ASSIGNMENT = Pattern.compile(
            "(?i)\\b(password|passwd|pwd|secret|token|api[_-]?key|apikey|access[_-]?key|"
                    + "auth|credential|private[_-]?key|client[_-]?secret)\\b"
                    + "\\s*[:=]\\s*[\"']?([^\\s\"',;]{12,256})[\"']?");

    private final Fingerprints fingerprints;

    public SecretGuardrail(Fingerprints fingerprints) {
        this.fingerprints = fingerprints;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public GuardrailCheck check() {
        return GuardrailCheck.SECRET;
    }

    @Override
    public boolean supports(Phase phase) {
        return true;
    }

    @Override
    public int order() {
        return 15;
    }

    @Override
    public String description() {
        return "Finds credentials: known key shapes for the major providers, private keys, "
                + "connection strings, and high-entropy values assigned to secret-named fields.";
    }

    @Override
    public GuardrailResult execute(GuardrailExecutionContext context) {
        long started = System.nanoTime();
        String raw = context.primaryText();
        if (raw == null || raw.isBlank()) {
            return GuardrailResult.clean(ID, check(), Duration.ofNanos(System.nanoTime() - started));
        }

        CheckSetting setting = context.settingFor(check());
        // The original, not the normalised form: secrets are case-sensitive, and
        // lowercasing an AWS key destroys the very shape being matched.
        NormalizedText text = NormalizedText.identity(raw);
        String field = context.primaryField();

        List<Evidence> evidence = new ArrayList<>();
        Severity worst = Severity.INFO;

        for (KnownSecret secret : KnownSecret.values()) {
            for (TextSpan span : PatternScanner.scan(secret.pattern, text, field, 10)) {
                String matched = substring(raw, span);
                evidence.add(Evidence.builder(ID, check())
                        .ruleId(secret.name())
                        .severity(Severity.CRITICAL)
                        .confidence(0.95d)
                        .span(span)
                        .matchedFingerprint(fingerprints.of(matched))
                        .maskedExcerpt(Fingerprints.mask(matched))
                        .reason("the text contains what appears to be a " + secret.label)
                        .retention(context.profile().evidenceRetention())
                        .build());
                worst = Severity.CRITICAL;
            }
        }

        worst = Severity.max(worst, scanEntropyTier(context, setting, text, field, raw, evidence));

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
                        ? "the request contains what appears to be a credential"
                        : "the response contains what appears to be a credential")
                .duration(elapsed)
                .build();
    }

    private Severity scanEntropyTier(GuardrailExecutionContext context, CheckSetting setting,
                                     NormalizedText text, String field, String raw,
                                     List<Evidence> evidence) {
        double threshold = setting.numericOption(OPTION_ENTROPY_THRESHOLD)
                .orElse(DEFAULT_ENTROPY_THRESHOLD);

        Severity worst = Severity.INFO;
        for (TextSpan span : PatternScanner.scan(SECRET_ASSIGNMENT, text, field, 10)) {
            String assignment = substring(raw, span);
            String value = valueOf(assignment);
            if (value == null || !Entropy.looksRandom(value, threshold)) {
                continue;
            }
            // Already covered by a known-shape match at the same location; reporting
            // it twice inflates the evidence count without adding information.
            if (overlapsExistingEvidence(evidence, span)) {
                continue;
            }
            evidence.add(Evidence.builder(ID, check())
                    .ruleId("HIGH_ENTROPY_ASSIGNMENT")
                    .severity(Severity.HIGH)
                    .confidence(0.65d)
                    .span(span)
                    .matchedFingerprint(fingerprints.of(value))
                    .maskedExcerpt(Fingerprints.mask(value))
                    .reason("a high-entropy value is assigned to a field named as a credential")
                    .retention(context.profile().evidenceRetention())
                    .build());
            worst = Severity.max(worst, Severity.HIGH);
        }
        return worst;
    }

    private boolean overlapsExistingEvidence(List<Evidence> evidence, TextSpan span) {
        return evidence.stream()
                .map(Evidence::span)
                .filter(java.util.Objects::nonNull)
                .anyMatch(existing -> existing.overlaps(span));
    }

    /** The right-hand side of a {@code key: value} match. */
    private String valueOf(String assignment) {
        int separator = Math.max(assignment.indexOf('='), assignment.indexOf(':'));
        if (separator < 0 || separator + 1 >= assignment.length()) {
            return null;
        }
        return assignment.substring(separator + 1).trim().replaceAll("^[\"']|[\"']$", "");
    }

    private String substring(String text, TextSpan span) {
        int start = Math.max(0, Math.min(span.start(), text.length()));
        int end = Math.max(start, Math.min(span.end(), text.length()));
        return text.substring(start, end);
    }
}
