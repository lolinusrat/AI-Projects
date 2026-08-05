package com.enterprise.ai.runtime.common.spi;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.retrieval.RetrievedContext;
import reactor.core.publisher.Flux;

/**
 * One retrieval strategy.
 *
 * <p>The seam that keeps vector search, graph traversal and hybrid ranking from
 * leaking into the pipeline. {@link ContextBuilder} selects and merges; a
 * {@code Retriever} only knows how to find documents.
 *
 * <p>Returns a {@link Flux} rather than a list so a hybrid builder can merge
 * several retrievers' results as they arrive, instead of waiting for the slowest
 * corpus before ranking anything.
 */
public interface Retriever {

    /** The strategy name recorded on {@link RetrievedContext#strategy()} and on metrics. */
    String strategy();

    /**
     * @param context the request in flight
     * @param topK    how many documents to return at most
     * @return retrieved documents, most relevant first
     */
    Flux<RetrievedContext.RetrievedDocument> retrieve(ExecutionContext context, int topK);

    /** Whether this retriever can serve the request at all, e.g. has a corpus configured for it. */
    default boolean supports(ExecutionContext context) {
        return true;
    }
}
