package com.enterprise.ai.guardrail.output.support;

import java.text.BreakIterator;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Sentence and word splitting for the groundedness checks.
 *
 * <p>Both {@link com.enterprise.ai.guardrail.output.GroundednessGuardrail} and
 * {@link com.enterprise.ai.guardrail.output.CitationValidationGuardrail} need to
 * reason sentence by sentence, and both need a comparable bag of words per
 * sentence. Kept here so their notion of "a sentence" cannot drift apart, which
 * would make their findings inconsistent about the same text.
 */
public final class Tokens {

    /**
     * Words too common to carry evidence of grounding.
     *
     * <p>A short list rather than a full stop-word corpus. The overlap measure
     * asks whether a claim's <em>content</em> appears in the source, and function
     * words appear in every sentence in the language — leaving them in means a
     * fabricated sentence scores 40% overlap with any document purely by sharing
     * "the", "of" and "is", which is enough to hide a hallucination under a naive
     * threshold.
     */
    private static final Set<String> STOP_WORDS = Set.of(
            "a", "an", "and", "are", "as", "at", "be", "been", "but", "by", "can", "could",
            "did", "do", "does", "for", "from", "had", "has", "have", "he", "her", "his",
            "how", "i", "if", "in", "into", "is", "it", "its", "may", "might", "must", "no",
            "not", "of", "on", "or", "our", "she", "should", "so", "some", "such", "than",
            "that", "the", "their", "them", "then", "there", "these", "they", "this", "to",
            "was", "we", "were", "what", "when", "where", "which", "who", "will", "with",
            "would", "you", "your");

    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}][\\p{L}\\p{N}'-]*");

    /** Numbers, percentages, currency amounts and years: the specifics worth checking. */
    private static final Pattern SPECIFIC = Pattern.compile(
            "\\b(\\p{Sc}\\s?\\d[\\d,.]*\\s*(k|m|bn|billion|million|thousand)?"
                    + "|\\d[\\d,.]*\\s*(%|percent)"
                    + "|\\b(19|20)\\d{2}\\b"
                    + "|\\b\\d[\\d,.]*\\b)");

    private Tokens() {
    }

    /**
     * Splits text into sentences.
     *
     * <p>{@link BreakIterator} rather than splitting on {@code [.!?]}, because the
     * naive split breaks on "Inc.", "3.5" and "e.g.", and a groundedness check that
     * chops a claim in half scores both halves as unsupported. Locale-sensitive
     * boundary analysis is not perfect either, but it is right about the cases
     * that occur constantly in business prose.
     */
    public static List<String> sentences(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        List<String> sentences = new ArrayList<>();
        BreakIterator iterator = BreakIterator.getSentenceInstance(Locale.ROOT);
        iterator.setText(text);
        int start = iterator.first();
        for (int end = iterator.next(); end != BreakIterator.DONE; start = end, end = iterator.next()) {
            String sentence = text.substring(start, end).trim();
            if (!sentence.isEmpty()) {
                sentences.add(sentence);
            }
        }
        return sentences;
    }

    /** Content words, lower-cased, with stop words and single characters removed. */
    public static Set<String> contentWords(String text) {
        Set<String> words = new HashSet<>();
        if (text == null) {
            return words;
        }
        java.util.regex.Matcher matcher = WORD.matcher(text.toLowerCase(Locale.ROOT));
        while (matcher.find()) {
            String word = matcher.group();
            if (word.length() > 1 && !STOP_WORDS.contains(word)) {
                words.add(word);
            }
        }
        return words;
    }

    /**
     * The specific, checkable facts in a sentence: figures, percentages, years.
     *
     * <p>These are what a groundedness check can actually adjudicate. Whether a
     * sentence's <em>argument</em> is supported by a document is a question for an
     * entailment model; whether the document contains the number 47.3 is a question
     * this service can answer exactly, and an invented figure is both the most
     * common and the most consequential kind of fabrication in business use.
     */
    public static Set<String> specifics(String text) {
        Set<String> specifics = new HashSet<>();
        if (text == null) {
            return specifics;
        }
        java.util.regex.Matcher matcher = SPECIFIC.matcher(text);
        while (matcher.find()) {
            specifics.add(normaliseNumber(matcher.group()));
        }
        return specifics;
    }

    /**
     * Normalises a figure so that presentational differences do not read as
     * fabrication: {@code $1,200.00}, {@code 1200} and {@code 1,200} are one fact.
     */
    public static String normaliseNumber(String value) {
        String digits = value.replaceAll("[^0-9.]", "");
        if (digits.isEmpty()) {
            return value.trim().toLowerCase(Locale.ROOT);
        }
        // Strip a trailing zero-only decimal so 1200.00 and 1200 compare equal.
        if (digits.contains(".")) {
            digits = digits.replaceAll("0+$", "").replaceAll("\\.$", "");
        }
        return digits;
    }

    /**
     * The fraction of {@code claim}'s content words that appear in {@code source}.
     *
     * <p>One as the empty case: a sentence with no content words — "Of course." —
     * makes no factual claim, so calling it ungrounded would flag every polite
     * acknowledgement a model produces.
     */
    public static double overlap(Set<String> claim, Set<String> source) {
        if (claim.isEmpty()) {
            return 1.0d;
        }
        long shared = claim.stream().filter(source::contains).count();
        return (double) shared / claim.size();
    }
}
