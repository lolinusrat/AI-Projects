package com.enterprise.ai.guardrail.common.text;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A {@link CharSequence} that aborts a regex match after a bounded amount of work.
 *
 * <h2>Why this exists</h2>
 *
 * <p>Java's regex engine backtracks, and has no timeout. A pattern like
 * {@code (a+)+$} against a few dozen characters takes exponential time — minutes,
 * then hours, on one CPU core, inside a request. There is no interrupt, no
 * cancellation, and no supported way to stop it: {@code Thread.interrupt()} does
 * not affect a running match, and a {@code Mono.timeout()} around it releases the
 * <em>subscriber</em> while the thread stays pinned at 100% forever. A handful of
 * such requests takes out every event-loop thread the service has.
 *
 * <p>This service is unusually exposed to that. It runs regular expressions
 * against attacker-controlled text by design, and — worse — it runs regular
 * expressions <em>that arrive as published configuration</em> against that text.
 * A catastrophic pattern is therefore reachable two ways: an attacker crafting
 * input that makes an existing pattern backtrack, or a badly-written business rule
 * shipped from the Control Plane. The policy compiler screens patterns for known
 * bad shapes, but screening regexes for catastrophic behaviour is undecidable in
 * general, so the screen cannot be the only defence.
 *
 * <p>The trick used here is the standard one: the engine reads the subject through
 * {@link #charAt(int)}, so counting reads bounds the work. Past the limit,
 * {@code charAt} throws, the match unwinds, and the caller treats it as a detector
 * failure — which the profile's failure mode then handles like any other. Cost is
 * one comparison and one increment per character read.
 *
 * <p>Not thread-safe, and not meant to be: one instance wraps one match.
 */
public final class BoundedCharSequence implements CharSequence {

    /**
     * Reads allowed per match, as a multiple of the subject's length.
     *
     * <p>A linear-time match reads each character a small number of times. Ten
     * thousand times the length is far beyond anything a well-behaved pattern
     * needs and far below what a catastrophic one consumes, so the bound
     * separates them cleanly without tuning per pattern.
     */
    private static final int DEFAULT_READS_PER_CHARACTER = 10_000;

    private final CharSequence delegate;
    private final long limit;
    private long reads;

    public BoundedCharSequence(CharSequence delegate, long limit) {
        this.delegate = delegate;
        this.limit = limit;
    }

    /** Wraps {@code text} with a bound derived from its length. */
    public static BoundedCharSequence wrap(CharSequence text) {
        long budget = Math.max(1_000_000L, (long) text.length() * DEFAULT_READS_PER_CHARACTER);
        return new BoundedCharSequence(text, budget);
    }

    /**
     * Runs {@code pattern} against {@code text} under a work bound.
     *
     * <p>Returns a matcher positioned before the first match, exactly as
     * {@link Pattern#matcher} does. The bound applies across every operation on
     * the returned matcher, so a caller iterating {@code find()} in a loop shares
     * one budget rather than getting a fresh one per match.
     */
    public static Matcher matcher(Pattern pattern, CharSequence text) {
        return pattern.matcher(wrap(text));
    }

    /** Thrown when a match exceeds its budget. */
    public static final class BudgetExceededException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        BudgetExceededException(long limit) {
            super("regular expression exceeded its budget of " + limit + " character reads; "
                    + "the pattern is backtracking catastrophically on this input");
        }
    }

    @Override
    public char charAt(int index) {
        if (++reads > limit) {
            throw new BudgetExceededException(limit);
        }
        return delegate.charAt(index);
    }

    @Override
    public int length() {
        return delegate.length();
    }

    @Override
    public CharSequence subSequence(int start, int end) {
        // Shares the read counter with its parent, so a pattern that recurses into
        // subsequences cannot reset its own budget.
        BoundedCharSequence child = new BoundedCharSequence(delegate.subSequence(start, end), limit);
        child.reads = reads;
        return child;
    }

    @Override
    public String toString() {
        return delegate.toString();
    }
}
