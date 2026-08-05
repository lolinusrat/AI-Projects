package com.enterprise.ai.guardrail.policy;

import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/**
 * Screens regular expressions arriving in published policy.
 *
 * <p>A business rule can carry a pattern, which means the Control Plane can hand
 * this service a regex to run against every request on a profile. That is a
 * supply chain, and {@code (a+)+$} in it is a denial of service against every
 * tenant using the profile — one that no amount of horizontal scaling helps with,
 * because each request pins a core indefinitely.
 *
 * <h2>What this can and cannot do</h2>
 *
 * <p>Deciding whether an arbitrary regex backtracks catastrophically is
 * undecidable in general, so this is a screen, not a proof. It rejects the shapes
 * that account for essentially all real incidents — nested quantifiers,
 * quantified alternations that overlap, unbounded repetition of an optional group
 * — and it will miss an adversarially-constructed pattern designed to evade it.
 *
 * <p>Which is why it is the <em>second</em> line of defence rather than the only
 * one. Every match this service runs goes through
 * {@link com.enterprise.ai.guardrail.common.text.BoundedCharSequence}, which bounds
 * the work regardless of what the pattern does. This screen exists to turn a
 * class of bad patterns into a loud policy-rejection at publication time, when a
 * human is present to fix it, rather than a stream of detector failures at 3am.
 */
public final class RegexSafety {

    /**
     * A quantifier applied to a group that itself ends in a quantifier:
     * {@code (a+)+}, {@code (a*)*}, {@code (\d+)*}. The canonical exponential shape.
     */
    private static final Pattern NESTED_QUANTIFIER = Pattern.compile(
            "\\([^)]*[+*]\\s*\\)\\s*[+*]");

    /**
     * A quantified group containing an alternation: {@code (a|ab)+}. Exponential
     * when the branches can match the same text, which the screen cannot tell, so
     * it rejects the shape.
     */
    private static final Pattern QUANTIFIED_ALTERNATION = Pattern.compile(
            "\\([^)]*\\|[^)]*\\)\\s*[+*]");

    /** A quantifier applied to something already optional: {@code (a?)+}. */
    private static final Pattern QUANTIFIED_OPTIONAL = Pattern.compile(
            "\\([^)]*\\?\\s*\\)\\s*[+*]");

    /**
     * A bounded repetition with a large upper bound: {@code (x){1,10000}}.
     * Not exponential, but a reliable way to make one match take a second.
     */
    private static final Pattern LARGE_BOUNDED_REPETITION = Pattern.compile(
            "\\{\\s*\\d*\\s*,\\s*(\\d{4,})\\s*\\}");

    /** Patterns beyond this length are rejected unreviewed; nothing legitimate is longer. */
    private static final int MAX_PATTERN_LENGTH = 1_000;

    private RegexSafety() {
    }

    /**
     * Compiles {@code pattern}, or explains why it was refused.
     *
     * <p>Case-insensitive, because detector input is already normalised to lower
     * case and a rule author writing {@code Acme} should not silently match
     * nothing.
     *
     * @return the compiled pattern, or empty with the reason in {@code rejection}
     */
    public static Result compile(String pattern) {
        if (pattern == null || pattern.isBlank()) {
            return Result.rejected("pattern is empty");
        }
        if (pattern.length() > MAX_PATTERN_LENGTH) {
            return Result.rejected("pattern exceeds " + MAX_PATTERN_LENGTH + " characters");
        }
        Optional<String> unsafe = describeUnsafeShape(pattern);
        if (unsafe.isPresent()) {
            return Result.rejected(unsafe.get());
        }
        try {
            return Result.accepted(Pattern.compile(pattern, Pattern.CASE_INSENSITIVE));
        } catch (PatternSyntaxException e) {
            return Result.rejected("pattern does not compile: " + e.getDescription());
        }
    }

    private static Optional<String> describeUnsafeShape(String pattern) {
        if (NESTED_QUANTIFIER.matcher(pattern).find()) {
            return Optional.of("pattern nests a quantifier inside a quantified group, "
                    + "which backtracks exponentially");
        }
        if (QUANTIFIED_ALTERNATION.matcher(pattern).find()) {
            return Optional.of("pattern quantifies a group containing an alternation, "
                    + "which backtracks exponentially when the branches overlap");
        }
        if (QUANTIFIED_OPTIONAL.matcher(pattern).find()) {
            return Optional.of("pattern quantifies an already-optional group, "
                    + "which backtracks exponentially");
        }
        java.util.regex.Matcher bounded = LARGE_BOUNDED_REPETITION.matcher(pattern);
        if (bounded.find()) {
            return Optional.of("pattern repeats up to " + bounded.group(1)
                    + " times, which makes a single match unboundedly slow");
        }
        return Optional.empty();
    }

    /** The outcome of screening one pattern. */
    public record Result(Pattern pattern, String rejection) {

        static Result accepted(Pattern pattern) {
            return new Result(pattern, null);
        }

        static Result rejected(String reason) {
            return new Result(null, reason);
        }

        public boolean isAccepted() {
            return pattern != null;
        }
    }

    /** The shapes this screen rejects, for the rule-development documentation. */
    public static List<String> rejectedShapes() {
        return List.of(
                "a quantifier on a group ending in a quantifier, such as (a+)+",
                "a quantifier on a group containing an alternation, such as (a|ab)+",
                "a quantifier on an optional group, such as (a?)+",
                "a bounded repetition of 1000 or more",
                "a pattern longer than " + MAX_PATTERN_LENGTH + " characters");
    }
}
