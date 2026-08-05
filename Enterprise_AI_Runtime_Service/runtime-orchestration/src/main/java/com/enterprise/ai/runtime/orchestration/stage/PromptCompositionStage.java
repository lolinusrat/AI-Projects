package com.enterprise.ai.runtime.orchestration.stage;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.spi.PromptComposer;
import com.enterprise.ai.runtime.orchestration.ExecutionStage;
import reactor.core.publisher.Mono;

/** Builds the final prompt from the template, variables, retrieved context and history. */
public class PromptCompositionStage implements ExecutionStage {

    private final PromptComposer composer;

    public PromptCompositionStage(PromptComposer composer) {
        this.composer = composer;
    }

    @Override
    public String name() {
        return "composition";
    }

    @Override
    public int order() {
        return ORDER_COMPOSITION;
    }

    @Override
    public Mono<Void> execute(ExecutionContext context) {
        return composer.compose(context).doOnNext(context::composedPrompt).then();
    }
}
