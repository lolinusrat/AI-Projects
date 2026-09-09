package com.enterprise.ai.guardrail.orchestrator;

import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.evidence.Evidence;
import com.enterprise.ai.guardrail.common.evidence.TextSpan;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Removes offending spans from text.
 *
 * <h2>Two details that are easy to get wrong and expensive to get wrong</h2>
 *
 * <p><strong>Replace from the end.</strong> Every replacement changes the length of
 * the string, so any span after the edit point shifts. Working forwards means the
 * second replacement lands at the wrong offset and every subsequent one is worse —
 * which in this context means a card number left intact while the surrounding
 * sentence is deleted. Working backwards keeps every not-yet-applied offset valid,
 * because nothing before the edit moves.
 *
 * <p><strong>Merge overlaps first.</strong> Detectors run independently and
 * routinely find the same text: a connection string is a credential to the secret
 * scanner and contains a password to the PII detector. Two overlapping
 * replacements would corrupt the string — the second would cut into the
 * placeholder the first inserted. Merging into disjoint spans first makes each
 * replacement independent.
 *
 * <h2>Redaction is not always the right answer</h2>
 *
 * <p>A response that is more placeholder than prose is worse than a refusal: it
 * tells the caller nothing while implying it answered. {@link #redact} therefore
 * reports how much it removed, and the decision engine escalates to a block when
 * that crosses the profile's threshold.
 */
public class Redactor {

    /** Above this fraction removed, redaction is not producing a usable answer. */
    private static final double UNUSABLE_THRESHOLD = 0.5d;

    /**
     * Applies every redactable span the results found.
     *
     * <p>Only spans in the phase's primary field are applied. Redacting the system
     * prompt would be meaningless — the caller never sees it — and redacting a
     * retrieved document would be worse, because that document is not what is being
     * returned and the edit would go nowhere.
     */
    public Result redact(GuardrailExecutionContext context, List<GuardrailResult> results) {
        String original = context.primaryText();
        if (original == null || original.isEmpty()) {
            return new Result(original, 0, 0.0d);
        }

        String field = context.primaryField();
        List<Replacement> replacements = collect(results, field);
        if (replacements.isEmpty()) {
            return new Result(original, 0, 0.0d);
        }

        List<Replacement> merged = merge(replacements);

        StringBuilder redacted = new StringBuilder(original);
        int removed = 0;
        // Descending, so that offsets ahead of each edit stay valid.
        for (int index = merged.size() - 1; index >= 0; index--) {
            Replacement replacement = merged.get(index);
            int start = Math.max(0, Math.min(replacement.start, redacted.length()));
            int end = Math.max(start, Math.min(replacement.end, redacted.length()));
            removed += end - start;
            redacted.replace(start, end, replacement.placeholder);
        }

        double fraction = (double) removed / original.length();
        return new Result(redacted.toString(), merged.size(), fraction);
    }

    private List<Replacement> collect(List<GuardrailResult> results, String field) {
        List<Replacement> replacements = new ArrayList<>();
        for (GuardrailResult result : results) {
            if (!result.completed() || !result.decision().isActionable()) {
                continue;
            }
            for (Evidence evidence : result.evidence()) {
                TextSpan span = evidence.span();
                if (span == null || !span.field().equals(field) || span.length() <= 0) {
                    continue;
                }
                replacements.add(new Replacement(span.start(), span.end(), placeholderFor(evidence)));
            }
        }
        return replacements;
    }

    /**
     * Merges overlapping and adjacent spans.
     *
     * <p>Adjacent as well as overlapping: two spans separated by a single space
     * produce {@code [redacted-x] [redacted-y]}, which is noisier than
     * {@code [redacted-x]} covering both and tells a reader nothing extra.
     */
    private List<Replacement> merge(List<Replacement> replacements) {
        replacements.sort(Comparator.comparingInt(Replacement::start)
                .thenComparingInt(Replacement::end));

        List<Replacement> merged = new ArrayList<>();
        Replacement current = null;
        for (Replacement replacement : replacements) {
            if (current == null) {
                current = replacement;
                continue;
            }
            if (replacement.start <= current.end + 1) {
                current = new Replacement(current.start, Math.max(current.end, replacement.end),
                        current.placeholder.equals(replacement.placeholder)
                                ? current.placeholder
                                : "[redacted]");
            } else {
                merged.add(current);
                current = replacement;
            }
        }
        if (current != null) {
            merged.add(current);
        }
        return merged;
    }

    /**
     * The placeholder for a finding.
     *
     * <p>Names the kind — {@code [redacted-credit-card]} — rather than a bare
     * marker, because a caller receiving a redacted response needs to know what was
     * removed to know whether to ask differently. The kind is not sensitive; the
     * value is, and that is what has gone.
     */
    private String placeholderFor(Evidence evidence) {
        String rule = evidence.ruleId();
        if (rule == null || rule.isBlank()) {
            return "[redacted]";
        }
        return "[redacted-" + rule.toLowerCase(Locale.ROOT).replace('_', '-') + "]";
    }

    private record Replacement(int start, int end, String placeholder) {
    }

    /**
     * The outcome of redacting.
     *
     * @param text            the redacted text
     * @param spansRedacted   how many disjoint spans were replaced
     * @param fractionRemoved how much of the original was removed, 0.0–1.0
     */
    public record Result(String text, int spansRedacted, double fractionRemoved) {

        public boolean changed() {
            return spansRedacted > 0;
        }

        /**
         * Whether so much was removed that serving this is worse than refusing.
         *
         * @see Redactor
         */
        public boolean isUnusable() {
            return fractionRemoved > UNUSABLE_THRESHOLD;
        }

        public Optional<String> redactedText() {
            return changed() ? Optional.of(text) : Optional.empty();
        }
    }
}
