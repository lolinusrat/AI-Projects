package com.enterprise.ai.runtime.evaluation.check;

import com.enterprise.ai.runtime.common.retrieval.RetrievedContext;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * A cheap lexical proxy for whether an answer came from the retrieved context.
 *
 * <h2>What this is and is not</h2>
 *
 * <p>It measures the fraction of the answer's content words that also appear in
 * the retrieved documents. That is a <em>proxy</em>, and a coarse one: a
 * faithful answer written in the model's own vocabulary scores low, and a
 * fluent fabrication that reuses the context's terminology scores high.
 *
 * <p>It is here because it costs microseconds and catches the blunt case — a
 * long confident answer with almost no lexical relationship to the documents it
 * claims to be based on. Real groundedness assessment is a model-graded task and
 * belongs in the Evaluation Service, asynchronously, where it can take a second
 * and cost a model call.
 *
 * <p>Configuring this as a <em>blocking</em> check is therefore usually a
 * mistake, and the threshold should be set low enough to catch only the obvious
 * failures. Used as an asynchronous signal it is genuinely useful: a sudden drop
 * in the fleet-wide average is a good early indicator that a corpus has drifted
 * or a prompt has regressed.
 */
public class GroundednessChecker {

    /**
     * Words carrying no topical signal.
     *
     * <p>Without removing them, every answer scores highly: "the", "of" and "is"
     * appear in any two English texts, and the metric would measure grammar
     * rather than grounding.
     */
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "a", "an", "and", "or", "but", "is", "are", "was", "were", "be", "been", "being",
            "to", "of", "in", "on", "at", "for", "with", "by", "from", "as", "that", "this", "these",
            "those", "it", "its", "has", "have", "had", "will", "would", "can", "could", "should",
            "may", "might", "do", "does", "did", "not", "no", "if", "then", "than", "so", "such");

    private static final int MINIMUM_WORD_LENGTH = 3;

    /**
     * Scores an answer against its context.
     *
     * @param output    generated text
     * @param retrieved the documents placed in the prompt
     * @return a score from 0.0 to 1.0, or 1.0 when there is nothing to check
     *         against — an answer given without retrieval cannot be ungrounded
     *         with respect to context that was never supplied
     */
    public double score(String output, RetrievedContext retrieved) {
        if (output == null || output.isBlank() || retrieved == null || retrieved.isEmpty()) {
            return 1.0d;
        }

        Set<String> contextWords = new HashSet<>();
        for (RetrievedContext.RetrievedDocument document : retrieved.documents()) {
            contextWords.addAll(contentWords(document.content()));
        }
        if (contextWords.isEmpty()) {
            return 1.0d;
        }

        Set<String> answerWords = contentWords(output);
        if (answerWords.isEmpty()) {
            return 1.0d;
        }

        long supported = answerWords.stream().filter(contextWords::contains).count();
        return (double) supported / answerWords.size();
    }

    private Set<String> contentWords(String text) {
        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^\\p{L}\\p{N}]+"))
                .filter(word -> word.length() >= MINIMUM_WORD_LENGTH)
                .filter(word -> !STOP_WORDS.contains(word))
                .collect(java.util.stream.Collectors.toSet());
    }
}
