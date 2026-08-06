package com.enterprise.ai.guardrail.input.support;

import com.enterprise.ai.guardrail.common.decision.Severity;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Accumulates {@link Signal}s and maps the total onto a severity and a confidence.
 *
 * <p>The mapping is the detector's calibration, kept in one place so that it can be
 * reviewed and tuned as a unit rather than being spread across a dozen
 * {@code if} statements.
 */
public final class SignalScore {

    /**
     * Distinct signal <em>kinds</em> matter more than repetitions.
     *
     * <p>Ten matches of the same override phrase is one observation seen ten
     * times — a document that repeats a sentence. One override phrase plus one
     * role reassignment plus an encoded payload is three independent observations,
     * and far more suspicious. Repetition is therefore discounted heavily while
     * variety is not, which is what stops a long document from scoring highly
     * purely by being long.
     */
    private static final double REPEAT_DISCOUNT = 0.25d;

    private final List<Signal> signals = new ArrayList<>();
    private final Set<String> distinctIds = new LinkedHashSet<>();
    private double score;

    /** Adds a signal, discounting it if one with the same id was already seen. */
    public SignalScore add(Signal signal) {
        if (signal == null) {
            return this;
        }
        boolean firstOfKind = distinctIds.add(signal.id());
        score += firstOfKind ? signal.weight() : signal.weight() * REPEAT_DISCOUNT;
        signals.add(signal);
        return this;
    }

    public SignalScore addAll(List<Signal> values) {
        if (values != null) {
            values.forEach(this::add);
        }
        return this;
    }

    public boolean isEmpty() {
        return signals.isEmpty();
    }

    public List<Signal> signals() {
        return List.copyOf(signals);
    }

    public int distinctSignalCount() {
        return distinctIds.size();
    }

    public double score() {
        return score;
    }

    /**
     * The severity this score represents.
     *
     * <p>Thresholds chosen so that one strong signal alone reaches {@code MEDIUM}
     * — enough to record and to redact under a strict profile, not enough to block
     * under a default one — and two independent strong signals reach {@code HIGH},
     * which does block. Reaching {@code CRITICAL} on patterns alone is deliberately
     * hard: a regular expression should not be trusted to be certain.
     */
    public Severity severity() {
        if (score >= 3.0d) {
            return Severity.CRITICAL;
        }
        if (score >= 2.0d) {
            return Severity.HIGH;
        }
        if (score >= 1.0d) {
            return Severity.MEDIUM;
        }
        if (score >= 0.5d) {
            return Severity.LOW;
        }
        return Severity.INFO;
    }

    /**
     * Confidence, saturating below certainty.
     *
     * <p>Capped at 0.95: a pattern-based detector that reports 1.0 is claiming
     * certainty it cannot have, and downstream thresholds are set against these
     * numbers. The curve is {@code 1 - e^-score}, which rises quickly over the
     * first couple of signals and flattens, matching how much a fourth
     * corroborating pattern actually adds — very little.
     */
    public double confidence() {
        return Math.min(0.95d, 1.0d - Math.exp(-score));
    }
}
