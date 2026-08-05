package com.enterprise.ai.guardrail.common.policy;

/**
 * How several detectors' conclusions become one.
 *
 * <p>Both strategies exist because they answer different questions, and a profile
 * that picks the wrong one gets predictable pathologies.
 */
public enum AggregationStrategy {

    /**
     * The most restrictive proposed decision wins.
     *
     * <p>The correct default, and the only defensible choice for safety checks:
     * one detector finding a leaked private key must block regardless of how many
     * others were content. Its weakness is that it cannot express "several weak
     * signals together are a problem" — three separate {@code MEDIUM} findings
     * decide exactly what one does.
     */
    HIGHEST_SEVERITY,

    /**
     * Findings accumulate a score, and the profile's threshold decides.
     *
     * <p>For the case highest-severity cannot express: an input that is mildly
     * injection-shaped, mildly jailbreak-shaped and mildly off-policy is more
     * suspicious than any one of those readings suggests. The risk is the mirror
     * image — a scoring bug can let a genuine {@code CRITICAL} be outvoted — so
     * {@link com.enterprise.ai.guardrail.common.decision.Severity#weight()} is
     * super-linear, and critical findings escalate on their own path regardless
     * of the score.
     */
    WEIGHTED
}
