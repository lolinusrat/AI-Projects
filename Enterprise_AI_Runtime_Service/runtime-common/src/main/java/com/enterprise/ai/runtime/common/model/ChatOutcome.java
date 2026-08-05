package com.enterprise.ai.runtime.common.model;

import java.util.Map;
import java.util.Objects;

/**
 * The completed result of an execution, including what the runtime decided and
 * what it cost.
 *
 * <p>The governance metadata is not decoration. {@code promptVersion},
 * {@code provider} and {@code model} are the fields that let someone answer, six
 * months later, why a particular answer looked the way it did — after the prompt
 * has been revised twice and the profile has been repointed at a different
 * vendor.
 *
 * @param content         the answer text
 * @param structuredJson  opaque JSON when the caller supplied a response schema
 * @param provider        provider the gateway selected
 * @param model           model the gateway selected
 * @param modelProfile    the profile that was executed
 * @param promptVersion   the approved prompt version that was resolved
 * @param usage           token accounting
 * @param cost            money
 * @param finishReason    why generation stopped
 * @param cached          whether this was served from the response cache
 * @param evaluationScore score when evaluation ran synchronously and produced one
 * @param metadata        small, bounded diagnostic annotations
 */
public record ChatOutcome(
        String content,
        String structuredJson,
        String provider,
        String model,
        String modelProfile,
        String promptVersion,
        TokenUsage usage,
        Cost cost,
        FinishReason finishReason,
        boolean cached,
        Double evaluationScore,
        Map<String, String> metadata) {

    public ChatOutcome {
        Objects.requireNonNull(content, "content");
        usage = usage == null ? TokenUsage.ZERO : usage;
        cost = cost == null ? Cost.ZERO_USD : cost;
        finishReason = finishReason == null ? FinishReason.UNKNOWN : finishReason;
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }

    /**
     * Returns a copy marked as cache-served.
     *
     * <p>Cost is zeroed deliberately. A cache hit spent no provider tokens, and
     * replaying the original cost would inflate chargeback by exactly the amount
     * the cache saved — turning the cache into a reporting liability. The
     * original usage is retained so the saving remains measurable.
     */
    public ChatOutcome asCacheHit() {
        return new ChatOutcome(content, structuredJson, provider, model, modelProfile, promptVersion,
                usage, Cost.ZERO_USD, FinishReason.CACHED, true, evaluationScore, metadata);
    }

    /** Returns a copy carrying an evaluation score. */
    public ChatOutcome withEvaluationScore(Double score) {
        return new ChatOutcome(content, structuredJson, provider, model, modelProfile, promptVersion,
                usage, cost, finishReason, cached, score, metadata);
    }

    /** Returns a copy whose content has been replaced, e.g. by a guardrail redaction. */
    public ChatOutcome withContent(String replacement) {
        return new ChatOutcome(replacement, structuredJson, provider, model, modelProfile, promptVersion,
                usage, cost, finishReason, cached, evaluationScore, metadata);
    }
}
