package com.enterprise.ai.guardrail.common.evidence;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.decision.Severity;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * One thing a detector found, recorded so the decision can be defended later.
 *
 * <h2>Why the matched text is not stored verbatim</h2>
 *
 * <p>The obvious design records the offending substring. It is also the design
 * that turns the audit table into the largest unencrypted collection of customer
 * PII and leaked API keys in the organisation — assembled, ironically, by the
 * component whose job was to stop those from spreading. A guardrail that detects
 * a private key and then writes the private key to a queryable table with a
 * seven-year retention policy has moved the breach, not prevented it.
 *
 * <p>So evidence records three things instead, and which of them are populated is
 * a policy decision, not a detector's:
 *
 * <ul>
 *   <li>{@link #span()} — <em>where</em> it was, which is what redaction needs and
 *       what a reviewer needs to find it in the original request.
 *   <li>{@link #matchedFingerprint()} — a salted digest, which answers "is this
 *       the same value we saw last week?" and "did this key appear in 400
 *       requests?" without holding the value.
 *   <li>{@link #maskedExcerpt()} — a masked preview such as {@code AKIA****9F2C},
 *       enough for a human to recognise which credential is meant.
 * </ul>
 *
 * <p>{@link RetentionClass#RAW} exists because some regulated investigations
 * genuinely require the original text, but it must be switched on deliberately in
 * the published policy, for a named use case, and it is recorded in the audit
 * trail when it is.
 *
 * @param guardrailId       the detector that produced this, for false-positive tuning
 * @param ruleId            the specific rule or pattern within it
 * @param check             the check the detector was answering
 * @param severity          how serious the detector judged it
 * @param confidence        0.0–1.0; how sure the detector is
 * @param span              where in the payload it sits, when the detector localised it
 * @param matchedFingerprint salted digest of the matched text, never the text
 * @param maskedExcerpt     a human-recognisable masked preview
 * @param reason            why this fired, in language safe to show a caller
 * @param retention         how much of the match this evidence is permitted to carry
 * @param observedAt        when the detector ran
 */
public record Evidence(
        String guardrailId,
        String ruleId,
        GuardrailCheck check,
        Severity severity,
        double confidence,
        TextSpan span,
        String matchedFingerprint,
        String maskedExcerpt,
        String reason,
        RetentionClass retention,
        Instant observedAt) {

    public Evidence {
        Objects.requireNonNull(guardrailId, "guardrailId");
        Objects.requireNonNull(check, "check");
        severity = severity == null ? Severity.MEDIUM : severity;
        retention = retention == null ? RetentionClass.FINGERPRINT : retention;
        observedAt = observedAt == null ? Instant.now() : observedAt;
        ruleId = ruleId == null ? guardrailId : ruleId;
        reason = reason == null ? check.name() : reason;
        confidence = clamp(confidence);
    }

    /**
     * Clamps rather than rejects.
     *
     * <p>Detector confidence is often a computed score, and a scoring change that
     * produces 1.0000000001 must not take down the request path. The value is
     * advisory — it tunes thresholds and ranks findings — so silently bounding it
     * is proportionate. A negative or NaN score is a bug, but a bug that should
     * surface as a low-confidence finding rather than a 500.
     */
    private static double clamp(double confidence) {
        if (Double.isNaN(confidence)) {
            return 0.0d;
        }
        return Math.max(0.0d, Math.min(1.0d, confidence));
    }

    public Optional<TextSpan> location() {
        return Optional.ofNullable(span);
    }

    /** Whether this evidence can drive a redaction, which needs a span. */
    public boolean isRedactable() {
        return span != null && span.length() > 0;
    }

    /** How much of the matched text an evidence record may carry. */
    public enum RetentionClass {

        /** Location only. The strictest setting; a span and nothing else. */
        LOCATION_ONLY,

        /** Location, a salted digest and a masked preview. The default. */
        FINGERPRINT,

        /**
         * The original matched text.
         *
         * <p>Requires an explicit grant in the published policy. Every record
         * written under this class is itself audited, because "who turned on raw
         * evidence capture for the payments use case, and when" is a question
         * somebody eventually asks.
         */
        RAW
    }

    /** Starts a builder for {@code guardrailId} answering {@code check}. */
    public static Builder builder(String guardrailId, GuardrailCheck check) {
        return new Builder(guardrailId, check);
    }

    /**
     * Assembles evidence.
     *
     * <p>A builder rather than the canonical constructor because detectors
     * populate different subsets — a size check has no span worth reporting, a
     * secret detector has a span but must never carry the value — and eleven
     * positional arguments at every call site is how the fingerprint and the raw
     * text end up swapped.
     */
    public static final class Builder {

        private final String guardrailId;
        private final GuardrailCheck check;
        private String ruleId;
        private Severity severity = Severity.MEDIUM;
        private double confidence = 0.5d;
        private TextSpan span;
        private String matchedFingerprint;
        private String maskedExcerpt;
        private String reason;
        private RetentionClass retention = RetentionClass.FINGERPRINT;
        private Instant observedAt;

        private Builder(String guardrailId, GuardrailCheck check) {
            this.guardrailId = Objects.requireNonNull(guardrailId, "guardrailId");
            this.check = Objects.requireNonNull(check, "check");
        }

        public Builder ruleId(String value) {
            this.ruleId = value;
            return this;
        }

        public Builder severity(Severity value) {
            this.severity = value;
            return this;
        }

        public Builder confidence(double value) {
            this.confidence = value;
            return this;
        }

        public Builder span(TextSpan value) {
            this.span = value;
            return this;
        }

        public Builder span(String field, int start, int end) {
            this.span = new TextSpan(field, start, end);
            return this;
        }

        public Builder matchedFingerprint(String value) {
            this.matchedFingerprint = value;
            return this;
        }

        public Builder maskedExcerpt(String value) {
            this.maskedExcerpt = value;
            return this;
        }

        public Builder reason(String value) {
            this.reason = value;
            return this;
        }

        public Builder retention(RetentionClass value) {
            this.retention = value;
            return this;
        }

        public Builder observedAt(Instant value) {
            this.observedAt = value;
            return this;
        }

        public Evidence build() {
            return new Evidence(guardrailId, ruleId, check, severity, confidence, span,
                    matchedFingerprint, maskedExcerpt, reason, retention, observedAt);
        }
    }
}
