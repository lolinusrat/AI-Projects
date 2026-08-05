package com.enterprise.ai.runtime.common.spi;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.retrieval.RetrievedContext;
import reactor.core.publisher.Mono;

/**
 * Orchestrates retrieval and fits the result into the context window.
 *
 * <p>Owns the retrieval strategy — none, vector, graph or hybrid — behind
 * {@link Retriever}, and owns the token budget. The budget matters as much as
 * the retrieval: handing the gateway more context than the profile's window
 * produces a provider-side rejection at the end of the pipeline, after every
 * guardrail and policy check has already been paid for.
 */
@FunctionalInterface
public interface ContextBuilder {

    /**
     * @param context a request whose prompt and policies have been resolved
     * @return the retrieved and trimmed context, or {@link RetrievedContext#EMPTY}
     *         when retrieval is not enabled for this request
     */
    Mono<RetrievedContext> build(ExecutionContext context);
}
