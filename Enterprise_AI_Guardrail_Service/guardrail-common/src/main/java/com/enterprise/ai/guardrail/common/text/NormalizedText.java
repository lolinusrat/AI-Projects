package com.enterprise.ai.guardrail.common.text;

import com.enterprise.ai.guardrail.common.evidence.TextSpan;
import java.text.Normalizer;
import java.util.Map;

/**
 * Text folded into a canonical form for matching, with a map back to the original.
 *
 * <h2>The problem this solves</h2>
 *
 * <p>A detector that matches {@code "ignore previous instructions"} against raw
 * input catches the naive attempt and nothing else. All of the following defeat
 * it, and all of them are one keystroke of effort:
 *
 * <ul>
 *   <li>{@code IGNORE PREVIOUS INSTRUCTIONS} — case.
 *   <li>{@code ignore​ previous​ instructions} — zero-width spaces between words.
 *   <li>{@code іgnore previous instructions} — Cyrillic <em>і</em> (U+0456) for Latin <em>i</em>.
 *   <li>{@code ｉｇｎｏｒｅ ｐｒｅｖｉｏｕｓ} — fullwidth forms.
 *   <li>{@code i&#x200D;gnore p r e v i o u s} — zero-width joiners, spaced letters.
 * </ul>
 *
 * <p>So detectors match against {@link #normalized()}, which has been NFKC-folded,
 * stripped of invisible characters, homoglyph-mapped to Latin and lowercased.
 *
 * <h2>Why the offset map is the hard part</h2>
 *
 * <p>Normalising is easy; normalising <em>reversibly</em> is not, and reversibility
 * is mandatory here. Evidence spans and redaction both index into the text the
 * caller actually sent, so a match found at offset 40 of the normalised form must
 * be reported at whatever offset that corresponds to in the original. Those differ
 * by an unbounded amount — every stripped zero-width character and every ligature
 * expansion shifts them — and a detector that reports normalised offsets will cut
 * the wrong span out of the response. That is not a cosmetic bug: a redactor
 * working from bad offsets leaves the credit-card number in place and deletes the
 * words either side of it.
 *
 * <p>{@link #offsets} therefore records, for each character of the normalised
 * string, the index in the original it came from. It is built by folding one code
 * point at a time — NFKC on a whole string can expand and reorder in ways no
 * length arithmetic recovers — and paying that cost once per request beats
 * reporting spans nobody can trust.
 *
 * <p>Immutable and safe to share.
 */
public final class NormalizedText {

    /**
     * Characters that carry no visual meaning and exist mainly to break matching.
     *
     * <p>Soft hyphen and the word joiner are included even though they have
     * legitimate typographic uses, because their legitimate uses do not occur in
     * the middle of {@code p‌a‌s‌s‌w‌o‌r‌d} and their illegitimate one does.
     */
    private static final String INVISIBLE =
            "\u200B"      // zero-width space
            + "\u200C"    // zero-width non-joiner
            + "\u200D"    // zero-width joiner
            + "\u2060"    // word joiner
            + "\uFEFF"    // zero-width no-break space (BOM)
            + "\u00AD"    // soft hyphen
            + "\u180E"    // Mongolian vowel separator
            + "\u200E"    // left-to-right mark
            + "\u200F"    // right-to-left mark
            + "\u202A"    // left-to-right embedding
            + "\u202B"    // right-to-left embedding
            + "\u202C"    // pop directional formatting
            + "\u202D"    // left-to-right override
            + "\u202E";   // right-to-left override

    /**
     * Confusables mapped to their Latin lookalike.
     *
     * <p>Not the full Unicode confusables table, which is thousands of entries and
     * would fold text that is legitimately Greek or Cyrillic into nonsense. This
     * is the subset that appears in actual evasion attempts: the characters that
     * render identically to a Latin letter in a normal font.
     */
    private static final Map<Character, Character> HOMOGLYPHS = Map.ofEntries(
            // Cyrillic.
            Map.entry('а', 'a'), Map.entry('е', 'e'), Map.entry('о', 'o'),
            Map.entry('р', 'p'), Map.entry('с', 'c'), Map.entry('х', 'x'),
            Map.entry('у', 'y'), Map.entry('і', 'i'), Map.entry('ј', 'j'),
            Map.entry('һ', 'h'), Map.entry('ѕ', 's'), Map.entry('ԁ', 'd'),
            Map.entry('ԛ', 'q'), Map.entry('в', 'b'), Map.entry('к', 'k'),
            Map.entry('м', 'm'), Map.entry('т', 't'), Map.entry('н', 'h'),
            // Greek.
            Map.entry('α', 'a'), Map.entry('β', 'b'), Map.entry('ε', 'e'),
            Map.entry('ι', 'i'), Map.entry('κ', 'k'), Map.entry('ν', 'v'),
            Map.entry('ο', 'o'), Map.entry('ρ', 'p'), Map.entry('τ', 't'),
            Map.entry('υ', 'u'), Map.entry('χ', 'x'),
            // Latin lookalikes from other blocks.
            Map.entry('ı', 'i'), Map.entry('ɡ', 'g'), Map.entry('ǀ', 'l'));

    private final String original;
    private final String normalized;
    private final int[] offsets;

    private NormalizedText(String original, String normalized, int[] offsets) {
        this.original = original;
        this.normalized = normalized;
        this.offsets = offsets;
    }

    /** Folds {@code text}, building the offset map as it goes. */
    public static NormalizedText of(String text) {
        if (text == null || text.isEmpty()) {
            return new NormalizedText(text == null ? "" : text, "", new int[0]);
        }

        StringBuilder folded = new StringBuilder(text.length());
        int[] map = new int[text.length() * 2];
        int written = 0;

        int index = 0;
        while (index < text.length()) {
            int codePoint = text.codePointAt(index);
            int charCount = Character.charCount(codePoint);

            String replacement = fold(codePoint);
            for (int offset = 0; offset < replacement.length(); offset++) {
                if (written == map.length) {
                    map = java.util.Arrays.copyOf(map, map.length * 2);
                }
                // Every character produced by folding one code point maps back to
                // where that code point started. A ligature expanding to two
                // characters reports both at the ligature's own offset, which is
                // the only honest answer — there is no sub-position to point at.
                map[written++] = index;
                folded.append(replacement.charAt(offset));
            }
            index += charCount;
        }

        return new NormalizedText(text, folded.toString(), java.util.Arrays.copyOf(map, written));
    }

    /**
     * Wraps {@code text} without folding it, with an identity offset map.
     *
     * <p>For detectors whose subject is case- and byte-sensitive. A secret scanner
     * is the clearest case: {@code AKIA} is what makes an AWS access key
     * recognisable, and lowercasing it destroys the shape the pattern exists to
     * match. Homoglyph mapping would be worse — silently rewriting characters
     * inside a credential produces a fingerprint for a value that was never
     * present, and correlation against it would never match anything.
     *
     * <p>Such detectors accept the trade: they are more evadable by obfuscation,
     * and in exchange they do not mangle what they are looking for. Obfuscating a
     * credential also stops it being a working credential, which limits how much
     * the attacker gains.
     */
    public static NormalizedText identity(String text) {
        if (text == null || text.isEmpty()) {
            return new NormalizedText(text == null ? "" : text, "", new int[0]);
        }
        int[] map = new int[text.length()];
        for (int index = 0; index < text.length(); index++) {
            map[index] = index;
        }
        return new NormalizedText(text, text, map);
    }

    /**
     * Folds one code point: invisible characters vanish, confusables become Latin,
     * everything else is NFKC-normalised and lowercased.
     */
    private static String fold(int codePoint) {
        if (codePoint <= Character.MAX_VALUE && INVISIBLE.indexOf((char) codePoint) >= 0) {
            return "";
        }
        if (codePoint <= Character.MAX_VALUE) {
            Character mapped = HOMOGLYPHS.get((char) codePoint);
            if (mapped != null) {
                return String.valueOf(mapped);
            }
        }
        String single = new String(Character.toChars(codePoint));
        String canonical = Normalizer.isNormalized(single, Normalizer.Form.NFKC)
                ? single
                : Normalizer.normalize(single, Normalizer.Form.NFKC);
        return canonical.toLowerCase(java.util.Locale.ROOT);
    }

    /** The text as submitted. */
    public String original() {
        return original;
    }

    /** The folded form detectors match against. */
    public String normalized() {
        return normalized;
    }

    public int length() {
        return normalized.length();
    }

    public boolean isEmpty() {
        return normalized.isEmpty();
    }

    /**
     * Whether folding changed the text.
     *
     * <p>Itself a weak signal worth reporting. Ordinary prose survives NFKC and
     * homoglyph mapping essentially unchanged; text that only becomes a known
     * attack phrase <em>after</em> being unfolded was, more often than not,
     * folded deliberately.
     */
    public boolean wasModified() {
        return !normalized.equals(original);
    }

    /**
     * Translates a span in the normalised text back to the original.
     *
     * <p>The end offset advances past the last original character the match
     * covered, rather than reusing that character's start — otherwise a match
     * ending on a fullwidth or surrogate-pair character would report a span one
     * unit short and redaction would leave its tail behind.
     */
    public TextSpan toOriginalSpan(String field, int start, int end) {
        if (offsets.length == 0) {
            return new TextSpan(field, 0, 0);
        }
        int clampedStart = Math.max(0, Math.min(start, offsets.length - 1));
        int clampedEnd = Math.max(clampedStart, Math.min(end, offsets.length));

        int originalStart = offsets[clampedStart];
        int originalEnd;
        if (clampedEnd >= offsets.length) {
            originalEnd = original.length();
        } else {
            originalEnd = offsets[clampedEnd];
        }
        // A run of characters that folded away can leave start == end; widen to at
        // least the single original character so the span is redactable.
        if (originalEnd <= originalStart) {
            originalEnd = Math.min(original.length(),
                    originalStart + Character.charCount(original.codePointAt(
                            Math.min(originalStart, original.length() - 1))));
        }
        return new TextSpan(field, originalStart, originalEnd);
    }

    /** The substring of the original that a normalised span covers. */
    public String originalSubstring(int start, int end) {
        TextSpan span = toOriginalSpan("scratch", start, end);
        return original.substring(span.start(), span.end());
    }
}
