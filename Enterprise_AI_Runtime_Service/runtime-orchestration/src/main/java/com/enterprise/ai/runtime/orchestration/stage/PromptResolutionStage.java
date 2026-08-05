package com.enterprise.ai.runtime.orchestration.stage;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.spi.PromptResolver;
import com.enterprise.ai.runtime.orchestration.ExecutionStage;
import reactor.core.publisher.Mono;

/** Resolves the prompt reference to the approved version that will run. */
public class PromptResolutionStage implements ExecutionStage {

    private final PromptResolver resolver;

    public PromptResolutionStage(PromptResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public String name() {
        return "prompt_resolution";
    }

    @Override
    public int order() {
        return ORDER_PROMPT_RESOLUTION;
    }

    @Override
    public Mono<Void> execute(ExecutionContext context) {
        return resolver.resolve(context).doOnNext(context::prompt).then();
    }
}
