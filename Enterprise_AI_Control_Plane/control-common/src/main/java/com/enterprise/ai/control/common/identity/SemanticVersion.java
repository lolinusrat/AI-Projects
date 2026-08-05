package com.enterprise.ai.control.common.identity;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonValue;
import java.util.Comparator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The version stamped on every immutable configuration version.
 *
 * <p>Semantic rather than sequential, because the number is read by humans
 * deciding whether to adopt a change. {@code 1.4.0 → 2.0.0} on a prompt tells an
 * application owner the variables may have changed and their call may stop
 * composing; {@code 1.4.0 → 1.4.1} tells them it is a wording fix they can take
 * without reading. A monotonic counter carries none of that, and the information
 * would end up in a free-text changelog nobody parses.
 *
 * @param major incompatible change to the contract this object presents
 * @param minor backward-compatible addition
 * @param patch backward-compatible correction
 */
public record SemanticVersion(int major, int minor, int patch)
        implements Comparable<SemanticVersion> {

    /** Accepts {@code 1}, {@code 1.2}, {@code 1.2.3}, and a leading {@code v}. */
    private static final Pattern PATTERN =
            Pattern.compile("^v?(\\d+)(?:\\.(\\d+))?(?:\\.(\\d+))?$");

    private static final Comparator<SemanticVersion> ORDER =
            Comparator.comparingInt(SemanticVersion::major)
                    .thenComparingInt(SemanticVersion::minor)
                    .thenComparingInt(SemanticVersion::patch);

    /** The version a brand new object starts at, before it has ever been published. */
    public static final SemanticVersion INITIAL = new SemanticVersion(1, 0, 0);

    public SemanticVersion {
        if (major < 0 || minor < 0 || patch < 0) {
            throw new IllegalArgumentException(
                    "version components must not be negative: " + major + "." + minor + "." + patch);
        }
    }

    /**
     * Parses a version string.
     *
     * <p>Tolerant on input — {@code v2}, {@code 2.1} and {@code 2.1.0} all parse
     * to the same value — and strict on output, since {@link #toString()} always
     * renders all three components. Two spellings of one version would otherwise
     * become two rows in a table whose uniqueness constraint is the whole point.
     *
     * @throws IllegalArgumentException if the string is not a version
     */
    @JsonCreator
    public static SemanticVersion parse(String text) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("version must not be blank");
        }
        Matcher matcher = PATTERN.matcher(text.trim());
        if (!matcher.matches()) {
            throw new IllegalArgumentException(
                    "not a semantic version: '" + text + "' (expected major[.minor[.patch]])");
        }
        return new SemanticVersion(
                Integer.parseInt(matcher.group(1)),
                matcher.group(2) == null ? 0 : Integer.parseInt(matcher.group(2)),
                matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3)));
    }

    /** Whether the string is a parseable version, without throwing to find out. */
    public static boolean isValid(String text) {
        return text != null && PATTERN.matcher(text.trim()).matches();
    }

    /** The version reached by applying {@code bump} to this one. */
    public SemanticVersion next(Bump bump) {
        return switch (bump) {
            case MAJOR -> new SemanticVersion(major + 1, 0, 0);
            case MINOR -> new SemanticVersion(major, minor + 1, 0);
            case PATCH -> new SemanticVersion(major, minor, patch + 1);
        };
    }

    /**
     * Whether {@code other} is a legal immediate successor of this version.
     *
     * <p>Enforced on every new version so history stays a chain rather than a set
     * of numbers someone typed. Skipping from {@code 1.2.0} to {@code 1.9.0}
     * leaves seven versions that never existed but that a rollback request will
     * happily ask for.
     */
    public boolean precedes(SemanticVersion other) {
        for (Bump bump : Bump.values()) {
            if (next(bump).equals(other)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int compareTo(SemanticVersion other) {
        return ORDER.compare(this, other);
    }

    @JsonValue
    @Override
    public String toString() {
        return major + "." + minor + "." + patch;
    }

    /** Which component a new version increments. */
    public enum Bump {

        /** The spec changed in a way that can break an existing caller. */
        MAJOR,

        /** Something was added; existing callers are unaffected. */
        MINOR,

        /** Something was corrected; behaviour is otherwise unchanged. */
        PATCH
    }
}
