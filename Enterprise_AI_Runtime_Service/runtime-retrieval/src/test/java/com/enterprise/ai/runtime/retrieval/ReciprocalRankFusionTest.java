package com.enterprise.ai.runtime.retrieval;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.retrieval.RetrievedContext.RetrievedDocument;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ReciprocalRankFusionTest {

    private final ReciprocalRankFusion fusion = new ReciprocalRankFusion();

    private static RetrievedDocument document(String id, double score) {
        return new RetrievedDocument(id, "v1", "content", score, id + ".pdf", Map.of());
    }

    @Test
    @DisplayName("a document ranked well by both retrievers beats one ranked first by only one")
    void rewardsAgreement() {
        // The behaviour hybrid retrieval is wanted for. "b" is second in both
        // lists; "a" and "c" are first in one list each.
        List<RetrievedDocument> vector = List.of(document("a", 0.99d), document("b", 0.80d));
        List<RetrievedDocument> graph = List.of(document("c", 12.0d), document("b", 8.0d));

        assertThat(fusion.fuse(List.of(vector, graph)))
                .extracting(RetrievedDocument::id)
                .startsWith("b");
    }

    @Test
    @DisplayName("incomparable score scales do not distort the merge")
    void ignoresRawScoreScales() {
        // A graph retriever emitting scores in the hundreds must not swamp a
        // cosine similarity bounded at 1.0. Only position is used.
        List<RetrievedDocument> smallScores = List.of(document("a", 0.01d));
        List<RetrievedDocument> hugeScores = List.of(document("b", 9999.0d));

        List<RetrievedDocument> fused = fusion.fuse(List.of(smallScores, hugeScores));

        assertThat(fused).hasSize(2);
        // Both were rank 1 in their own list, so they tie and both scores are equal.
        assertThat(fused.get(0).score()).isEqualTo(fused.get(1).score());
    }

    @Test
    @DisplayName("the same document from two retrievers is returned once")
    void deduplicates() {
        List<RetrievedDocument> first = List.of(document("a", 1.0d), document("b", 0.5d));
        List<RetrievedDocument> second = List.of(document("a", 3.0d));

        assertThat(fusion.fuse(List.of(first, second)))
                .extracting(RetrievedDocument::id)
                .containsExactly("a", "b");
    }

    @Test
    @DisplayName("fused scores replace the originals, so downstream sees one comparable scale")
    void restampsScores() {
        List<RetrievedDocument> fused = fusion.fuse(List.of(List.of(document("a", 0.42d))));

        assertThat(fused.get(0).score()).isNotEqualTo(0.42d);
        assertThat(fused.get(0).score()).isEqualTo(1.0d / 61.0d);
    }

    @Test
    void handlesEmptyInput() {
        assertThat(fusion.fuse(List.of())).isEmpty();
        assertThat(fusion.fuse(List.of(List.of(), List.of()))).isEmpty();
    }

    @Test
    @DisplayName("document content survives the merge")
    void preservesDocumentBody() {
        assertThat(fusion.fuse(List.of(List.of(document("a", 1.0d)))))
                .singleElement()
                .satisfies(document -> {
                    assertThat(document.content()).isEqualTo("content");
                    assertThat(document.source()).isEqualTo("a.pdf");
                    assertThat(document.version()).isEqualTo("v1");
                });
    }
}
