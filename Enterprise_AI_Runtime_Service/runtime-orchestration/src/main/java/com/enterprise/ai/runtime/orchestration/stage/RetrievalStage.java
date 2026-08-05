package com.enterprise.ai.runtime.orchestration.stage;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.spi.ContextBuilder;
import com.enterprise.ai.runtime.orchestration.ExecutionStage;
import reactor.core.publisher.Mono;

/** Retrieves and trims the context this request will be answered from. */
public class RetrievalStage implements ExecutionStage {

    private final ContextBuilder contextBuilder;

    public RetrievalStage(ContextBuilder contextBuilder) {
        this.contextBuilder = contextBuilder;
    }

    @Override
    public String name() {
        return "retrieval";
    }

    @Override
    public int order() {
        return ORDER_RETRIEVAL;
    }

    /** Skipped, and recorded as skipped, when the caller did not ask for retrieval. */
    @Override
    public boolean appliesTo(ExecutionContext context) {
        return context.invocation().retrieval().enabled();
    }

    @Override
    public Mono<Void> execute(ExecutionContext context) {
        return contextBuilder.build(context)
                .doOnNext(retrieved -> {
                    context.retrievedContext(retrieved);
                    context.putMetadata("retrieval.documents",
                            String.valueOf(retrieved.documents().size()));
                    context.putMetadata("retrieval.strategy", retrieved.strategy());
                })
                .then();
    }
}
