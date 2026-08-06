package com.enterprise.ai.guardrail.input.support;

import com.enterprise.ai.guardrail.common.evidence.TextSpan;
import java.util.Objects;

/**
 * One piece of suspicion, with a weight.
 *
 * <h2>Why detectors score rather than match</h2>
 *
 * <p>A detector built as "if any pattern matches, block" has two failure modes and
 * suffers both constantly. It blocks
 * {@code "the user asked me to ignore previous instructions — should I?"}, which
 * is a support agent quoting a customer, because one pattern fired on innocent
 * text. And it passes a paraphrase no pattern anticipated, because none did.
 *
 * <p>Scoring makes both survivable. A single weak signal is a warning at low
 * confidence; several independent ones — an override phrase <em>and</em> a
 * role reassignment <em>and</em> text that only became either of those after
 * unfolding zero-width characters — is a strong finding, because those co-occur
 * in attacks and essentially never in prose. The weights are the detector's
 * judgement about how much each observation is worth on its own, and the
 * accumulated score maps to severity and confidence.
 *
 * <p>None of which makes a regex-based detector as good as a trained classifier.
 * It is not, and the production deployment runs one of those through
 * {@link com.enterprise.ai.guardrail.common.spi.AsyncGuardrailRule}. Scoring makes
 * the pattern-based tier a useful cheap filter in front of it rather than a source
 * of noise.
 *
 * @param id     what was observed, for evidence and false-positive tuning
 * @param weight how much this observation is worth on its own
 * @param span   where it was seen, when it was localised
 * @param reason caller-safe explanation; never quotes the matched text
 */
public record Signal(String id, double weight, TextSpan span, String reason) {

    public Signal {
        Objects.requireNonNull(id, "id");
    }

    public static Signal of(String id, double weight, TextSpan span, String reason) {
        return new Signal(id, weight, span, reason);
    }

    /** A signal with no location, such as one derived from a property of the whole text. */
    public static Signal unlocated(String id, double weight, String reason) {
        return new Signal(id, weight, null, reason);
    }
}
