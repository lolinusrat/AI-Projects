package com.enterprise.ai.guardrail.common.decision;

/**
 * How serious a finding is, independent of what the policy does about it.
 *
 * <p>Severity and {@link Decision} are deliberately separate axes. A detector
 * reports what it saw and how bad it is; the policy decides whether that blocks.
 * The same {@code HIGH} PII finding blocks in one profile, redacts in another and
 * is merely recorded in a third — and no detector should have to know which
 * profile it is running under.
 *
 * <p>Declaration order is ascending seriousness, so {@link #compareTo} and
 * {@link #atLeast} work without a lookup table.
 */
public enum Severity {

    /** Recorded for context. Never on its own a reason to act. */
    INFO,

    /** A weak signal, or a finding whose impact is negligible. */
    LOW,

    /** A real finding that a reviewer should see, but not obviously harmful. */
    MEDIUM,

    /** Harmful, or a strong signal of an attempt to subvert the system. */
    HIGH,

    /** Unambiguous and severe: leaked credentials, confirmed exfiltration attempts. */
    CRITICAL;

    /** Whether this severity is at least as serious as {@code threshold}. */
    public boolean atLeast(Severity threshold) {
        return threshold == null || compareTo(threshold) >= 0;
    }

    /** The more serious of two severities, tolerating nulls. */
    public static Severity max(Severity left, Severity right) {
        if (left == null) {
            return right;
        }
        if (right == null) {
            return left;
        }
        return left.compareTo(right) >= 0 ? left : right;
    }

    /**
     * A numeric weight for weighted aggregation.
     *
     * <p>Super-linear on purpose. Weighted scoring exists so that several
     * moderate findings can add up to a decision, but it must not let a pile of
     * {@code LOW}s outvote one {@code CRITICAL} — a hundred weak signals are not
     * a leaked private key. The gaps widen fast enough that they cannot.
     */
    public double weight() {
        return switch (this) {
            case INFO -> 0.0d;
            case LOW -> 1.0d;
            case MEDIUM -> 4.0d;
            case HIGH -> 16.0d;
            case CRITICAL -> 64.0d;
        };
    }
}
