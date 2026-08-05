package com.enterprise.ai.runtime.common.retrieval;

import java.util.List;
import java.util.Map;

/**
 * Documents retrieved for one request, after merging and context-window trimming.
 *
 * @param documents      the documents that survived the token budget, most relevant first
 * @param estimatedTokens estimated token cost of rendering them into the prompt
 * @param truncated      whether documents were dropped to fit the budget
 * @param strategy       which retrieval strategy produced this, for observability
 */
public record RetrievedContext(
        List<RetrievedDocument> documents,
        int estimatedTokens,
        boolean truncated,
        String strategy) {

    public static final RetrievedContext EMPTY = new RetrievedContext(List.of(), 0, false, "none");

    public RetrievedContext {
        documents = documents == null ? List.of() : List.copyOf(documents);
        strategy = strategy == null ? "none" : strategy;
    }

    public boolean isEmpty() {
        return documents.isEmpty();
    }

    /**
     * A stable fingerprint of the retrieved set.
     *
     * <p>Part of the response cache key: the same prompt over a re-indexed corpus
     * is a different question, and serving a stale answer because only the prompt
     * was keyed is the classic RAG cache bug.
     */
    public String fingerprint() {
        if (documents.isEmpty()) {
            return "none";
        }
        StringBuilder joined = new StringBuilder();
        for (RetrievedDocument document : documents) {
            joined.append(document.id()).append(':').append(document.version()).append(';');
        }
        return Integer.toHexString(joined.toString().hashCode());
    }

    /**
     * One retrieved document.
     *
     * @param id       stable identifier in the source corpus
     * @param version  corpus version or revision, so a re-index invalidates caches
     * @param content  the text merged into the prompt
     * @param score    relevance score from the retriever
     * @param source   human-readable origin, surfaced for citation validation
     * @param metadata retriever-specific annotations
     */
    public record RetrievedDocument(
            String id,
            String version,
            String content,
            double score,
            String source,
            Map<String, String> metadata) {

        public RetrievedDocument {
            version = version == null ? "0" : version;
            content = content == null ? "" : content;
            metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
        }
    }
}
