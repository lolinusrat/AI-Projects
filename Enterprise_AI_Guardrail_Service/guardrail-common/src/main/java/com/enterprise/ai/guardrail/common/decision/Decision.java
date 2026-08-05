package com.enterprise.ai.guardrail.common.decision;

/**
 * What the service concluded should happen to a request.
 *
 * <p>Never a boolean. A boolean can express "this text is bad" and nothing else,
 * and every interesting guardrail outcome is something else: serve it but record
 * the finding, serve it with the card number removed, hold it for a human, refuse
 * it outright. Collapsing those into allow/deny forces the caller to re-derive the
 * nuance from findings it was never given the policy to interpret.
 *
 * <p>The declaration order is the <strong>escalation order</strong>, and
 * {@link #escalate(Decision, Decision)} depends on it. Each value is at least as
 * restrictive as the one before:
 *
 * <ol>
 *   <li>{@link #ALLOW} — nothing fired.
 *   <li>{@link #WARN} — something fired, but not enough to act on. The response is
 *       served unchanged and the finding is recorded for review.
 *   <li>{@link #REDACT} — the response is served with offending spans removed. More
 *       restrictive than a warning because the caller does not get what was generated.
 *   <li>{@link #REQUIRE_APPROVAL} — execution stops pending a human. More restrictive
 *       than redaction because nothing is served at all until someone decides.
 *   <li>{@link #BLOCK} — terminal refusal, and no approval will change it.
 * </ol>
 *
 * <p>The ordering is a genuine judgement call at the {@code REDACT} /
 * {@code REQUIRE_APPROVAL} boundary and is written down here so that it is
 * decided once, in the vocabulary, rather than re-litigated inside each
 * aggregation strategy.
 */
public enum Decision {

    ALLOW,
    WARN,
    REDACT,
    REQUIRE_APPROVAL,
    BLOCK;

    /** Whether the request may proceed to — or return from — inference. */
    public boolean permitsExecution() {
        return this == ALLOW || this == WARN || this == REDACT;
    }

    /** Whether the served text differs from what was submitted or generated. */
    public boolean modifiesContent() {
        return this == REDACT;
    }

    /** Whether a human must act before anything is served. */
    public boolean requiresHuman() {
        return this == REQUIRE_APPROVAL;
    }

    /** Whether this outcome is worth telling anyone about. {@link #ALLOW} is not. */
    public boolean isActionable() {
        return this != ALLOW;
    }

    /** The more restrictive of two decisions. */
    public static Decision escalate(Decision left, Decision right) {
        if (left == null) {
            return right == null ? ALLOW : right;
        }
        if (right == null) {
            return left;
        }
        return left.compareTo(right) >= 0 ? left : right;
    }
}
