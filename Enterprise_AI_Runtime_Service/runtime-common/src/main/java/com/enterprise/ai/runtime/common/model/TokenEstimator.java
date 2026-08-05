package com.enterprise.ai.runtime.common.model;

/**
 * A deliberately rough token estimate.
 *
 * <p>Used for two things only: trimming retrieved context to fit a model's
 * window, and checking a token ceiling before a request is allowed to run. Both
 * tolerate being approximately right and neither can wait for an exact answer,
 * because the exact answer only exists after the gateway has tokenised the
 * prompt with the provider's own tokeniser — by which point the money is spent.
 *
 * <p><strong>Never used for accounting.</strong> Token counts that reach the
 * usage ledger come from the gateway, which reports what the vendor billed. An
 * estimate in a chargeback report is a number that disagrees with the invoice,
 * and reconciling the two is a quarter of somebody's life.
 *
 * <p>The four-characters-per-token heuristic is the standard approximation for
 * English text under byte-pair encodings. It under-counts code and CJK text, so
 * the estimate is padded and callers treat it as a lower bound on cost.
 */
public final class TokenEstimator {

    private static final double CHARACTERS_PER_TOKEN = 4.0d;

    /** Per-message overhead most chat formats add for role delimiters. */
    private static final int MESSAGE_OVERHEAD_TOKENS = 4;

    /** Padding applied to compensate for text that tokenises worse than English prose. */
    private static final double SAFETY_MARGIN = 1.15d;

    /**
     * Estimates the tokens in a block of text.
     *
     * @param text the text; null counts as zero
     * @return an estimate, rounded up
     */
    public int estimate(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return (int) Math.ceil(text.length() / CHARACTERS_PER_TOKEN * SAFETY_MARGIN);
    }

    /**
     * Estimates the tokens in a whole prompt.
     *
     * @param system   system framing, may be null
     * @param messages conversation turns
     * @return an estimate including per-message overhead
     */
    public int estimatePrompt(String system, Iterable<Message> messages) {
        int total = estimate(system);
        if (messages != null) {
            for (Message message : messages) {
                total += estimate(message.content()) + MESSAGE_OVERHEAD_TOKENS;
            }
        }
        return total;
    }
}
