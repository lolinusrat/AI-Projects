package com.enterprise.ai.runtime.retrieval;

import com.enterprise.ai.runtime.common.retrieval.RetrievedContext.RetrievedDocument;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Merges several retrievers' results into one ranking.
 *
 * <p>Hybrid retrieval's real problem is not running two retrievers; it is
 * combining them. Their scores are not comparable — a vector retriever's cosine
 * similarity and a graph retriever's path weight live on different scales, and
 * normalising them requires knowing each retriever's score distribution, which
 * changes whenever a corpus is re-indexed.
 *
 * <p>Reciprocal rank fusion sidesteps that entirely by using only <em>position</em>:
 * each document scores {@code 1 / (k + rank)} in every list it appears in, and
 * the scores are summed. A document ranked well by two retrievers beats one
 * ranked brilliantly by a single retriever, which is the behaviour hybrid
 * retrieval is wanted for in the first place.
 *
 * <p>The constant {@code k = 60} is the value from the original Cormack et al.
 * formulation and is what most implementations use. It damps the influence of
 * the top few positions so one retriever's confident first result cannot
 * dominate the merged ranking on its own.
 */
public final class ReciprocalRankFusion {

    private static final double K = 60.0d;

    /**
     * Fuses ranked lists.
     *
     * @param rankings one ranked list per retriever, each most-relevant first
     * @return the merged ranking, most relevant first, deduplicated by document id
     */
    public List<RetrievedDocument> fuse(List<List<RetrievedDocument>> rankings) {
        Map<String, Fused> byId = new LinkedHashMap<>();

        for (List<RetrievedDocument> ranking : rankings) {
            for (int position = 0; position < ranking.size(); position++) {
                RetrievedDocument document = ranking.get(position);
                double contribution = 1.0d / (K + position + 1);
                byId.merge(document.id(), new Fused(document, contribution),
                        // Keep the first-seen copy of the document body. Two
                        // retrievers returning the same id with different text
                        // means one corpus is stale, and picking arbitrarily
                        // between them at least stays deterministic within a list.
                        (existing, addition) -> new Fused(existing.document(),
                                existing.score() + addition.score()));
            }
        }

        List<Fused> fused = new ArrayList<>(byId.values());
        fused.sort(Comparator.comparingDouble(Fused::score).reversed());

        // Re-stamp each document with its fused score so downstream consumers see
        // one comparable scale rather than whichever retriever's scale survived.
        return fused.stream()
                .map(entry -> new RetrievedDocument(
                        entry.document().id(), entry.document().version(), entry.document().content(),
                        entry.score(), entry.document().source(), entry.document().metadata()))
                .toList();
    }

    private record Fused(RetrievedDocument document, double score) {
    }
}
