package com.enterprise.ai.runtime.orchestration.stage;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.spi.PolicyResolver;
import com.enterprise.ai.runtime.orchestration.ExecutionStage;
import reactor.core.publisher.Mono;

/** Resolves every policy that applies to the request, as one consistent set. */
public class PolicyResolutionStage implements ExecutionStage {

    private final PolicyResolver resolver;

    public PolicyResolutionStage(PolicyResolver resolver) {
        this.resolver = resolver;
    }

    @Override
    public String name() {
        return "policy_resolution";
    }

    @Override
    public int order() {
        return ORDER_POLICY_RESOLUTION;
    }

    @Override
    public Mono<Void> execute(ExecutionContext context) {
        return resolver.resolve(context)
                .doOnNext(policies -> {
                    context.policies(policies);
                    // Recorded here so every later span, metric and log line
                    // carries the configuration version that governed the request.
                    context.putMetadata("policy.version", policies.version());
                    context.putMetadata("modelProfile", policies.modelProfile().name());
                })
                .then();
    }
}
