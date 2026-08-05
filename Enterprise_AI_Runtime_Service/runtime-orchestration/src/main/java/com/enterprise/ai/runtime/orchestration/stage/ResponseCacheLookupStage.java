package com.enterprise.ai.runtime.orchestration.stage;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.spi.ResponseCache;
import com.enterprise.ai.runtime.orchestration.ExecutionStage;
import reactor.core.publisher.Mono;

/**
 * Serves a cached answer when there is one, short-circuiting the rest of the
 * pipeline.
 *
 * <p>A hit skips the remaining pre-inference stages and inference itself, but
 * <strong>not</strong> usage reporting. A cache hit is still a request that has
 * to be attributed; a cache that quietly erases traffic from usage reports makes
 * every capacity and spend figure wrong in a direction nobody notices, because
 * the numbers only ever look better.
 *
 * <p>Input guardrails run <em>after</em> this stage, which is a deliberate
 * trade. The prompt that produced the cached answer was checked when it was
 * first executed, so a hit means an equivalent prompt has already passed. The
 * cost is that a guardrail policy tightened after the entry was written is not
 * applied until it expires — which is why cache TTLs are policy-configured and
 * short, and why publishing a stricter guardrail policy is documented as
 * requiring a cache drain.
 */
public class ResponseCacheLookupStage implements ExecutionStage {

    private final ResponseCache cache;

    public ResponseCacheLookupStage(ResponseCache cache) {
        this.cache = cache;
    }

    @Override
    public String name() {
        return "cache_lookup";
    }

    @Override
    public int order() {
        return ORDER_CACHE_LOOKUP;
    }

    @Override
    public boolean appliesTo(ExecutionContext context) {
        return context.requirePolicies().cache().enabled() && !context.invocation().cacheOptOut();
    }

    @Override
    public Mono<Void> execute(ExecutionContext context) {
        return cache.lookup(context)
                .doOnNext(cached -> {
                    context.shortCircuit(cached.asCacheHit());
                    context.putMetadata("cache", "hit");
                })
                .then();
    }
}
