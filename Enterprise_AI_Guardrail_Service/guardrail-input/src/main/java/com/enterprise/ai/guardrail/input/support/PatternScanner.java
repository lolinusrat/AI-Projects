package com.enterprise.ai.guardrail.input.support;

import com.enterprise.ai.guardrail.common.evidence.TextSpan;
import com.enterprise.ai.guardrail.common.text.BoundedCharSequence;
import com.enterprise.ai.guardrail.common.text.NormalizedText;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Runs a pattern over normalised text and reports spans in the original.
 *
 * <p>Three things every detector has to get right, gathered in one place so that
 * eleven detectors do not each get one of them wrong:
 *
 * <ol>
 *   <li>Match against the <em>normalised</em> form, so obfuscation does not defeat
 *       the pattern.
 *   <li>Report spans in the <em>original</em>, so redaction cuts the right text.
 *   <li>Bound the work, so a pathological input cannot pin a core.
 * </ol>
 *
 * <p>Matches are capped. A detector that returns one piece of evidence per match
 * turns a 100KB document full of email addresses into ten thousand evidence rows
 * for one request — which is a slow database, an unreadable audit trail and, at
 * the far end, an out-of-memory. The cap keeps the finding (which needs one
 * example) without the pathology.
 */
public final class PatternScanner {

    /** Matches recorded per pattern per field. Beyond this, the finding is the same. */
    public static final int DEFAULT_MATCH_LIMIT = 20;

    private PatternScanner() {
    }

    /**
     * Every span in {@code text} matching {@code pattern}, up to {@code limit}.
     *
     * <p>Returns empty rather than throwing when the match exceeds its work budget.
     * The caller — a detector — reports what it did find; the budget breach is
     * logged by {@link BoundedCharSequence} territory and treated as this pattern
     * finding nothing, which is honest: it did not finish looking.
     */
    public static List<TextSpan> scan(Pattern pattern, NormalizedText text, String field, int limit) {
        if (text == null || text.isEmpty()) {
            return List.of();
        }
        List<TextSpan> spans = new ArrayList<>();
        try {
            Matcher matcher = BoundedCharSequence.matcher(pattern, text.normalized());
            while (matcher.find() && spans.size() < limit) {
                spans.add(text.toOriginalSpan(field, matcher.start(), matcher.end()));
            }
        } catch (BoundedCharSequence.BudgetExceededException e) {
            return List.copyOf(spans);
        }
        return List.copyOf(spans);
    }

    public static List<TextSpan> scan(Pattern pattern, NormalizedText text, String field) {
        return scan(pattern, text, field, DEFAULT_MATCH_LIMIT);
    }

    /** Whether {@code pattern} matches at all. Cheaper than collecting spans. */
    public static boolean matches(Pattern pattern, NormalizedText text) {
        if (text == null || text.isEmpty()) {
            return false;
        }
        try {
            return BoundedCharSequence.matcher(pattern, text.normalized()).find();
        } catch (BoundedCharSequence.BudgetExceededException e) {
            return false;
        }
    }

    /** The first span matching {@code pattern}, or null. */
    public static TextSpan first(Pattern pattern, NormalizedText text, String field) {
        List<TextSpan> spans = scan(pattern, text, field, 1);
        return spans.isEmpty() ? null : spans.get(0);
    }
}
