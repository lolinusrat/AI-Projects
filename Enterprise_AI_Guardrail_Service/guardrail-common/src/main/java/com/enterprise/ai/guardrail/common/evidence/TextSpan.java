package com.enterprise.ai.guardrail.common.evidence;

import java.util.Objects;

/**
 * Where in a piece of text a finding sits.
 *
 * <p>Half-open, {@code [start, end)}, in {@code char} offsets into the field
 * named by {@link #field()} — the same convention as {@link String#substring}, so
 * redaction is a substring operation rather than an off-by-one hunt.
 *
 * <p>Offsets are into the <em>original</em> text, not any normalised form a
 * detector built internally. A detector that strips zero-width characters before
 * matching must map its match back before reporting, or the redactor will cut the
 * wrong span out of the text the caller actually sent.
 *
 * @param field the payload field the offsets index into, e.g. {@code userText}
 * @param start inclusive start offset
 * @param end   exclusive end offset
 */
public record TextSpan(String field, int start, int end) implements Comparable<TextSpan> {

    public TextSpan {
        Objects.requireNonNull(field, "field");
        if (start < 0) {
            throw new IllegalArgumentException("start must not be negative: " + start);
        }
        if (end < start) {
            throw new IllegalArgumentException("end (" + end + ") must not precede start (" + start + ")");
        }
    }

    public int length() {
        return end - start;
    }

    /** Whether two spans in the same field overlap. */
    public boolean overlaps(TextSpan other) {
        return field.equals(other.field) && start < other.end && other.start < end;
    }

    /** The smallest span covering both. Only meaningful for spans in the same field. */
    public TextSpan merge(TextSpan other) {
        if (!field.equals(other.field)) {
            throw new IllegalArgumentException("cannot merge spans in different fields: "
                    + field + " and " + other.field);
        }
        return new TextSpan(field, Math.min(start, other.start), Math.max(end, other.end));
    }

    /** Orders by field, then position — the order a redactor wants to walk them in. */
    @Override
    public int compareTo(TextSpan other) {
        int byField = field.compareTo(other.field);
        if (byField != 0) {
            return byField;
        }
        int byStart = Integer.compare(start, other.start);
        return byStart != 0 ? byStart : Integer.compare(end, other.end);
    }
}
