package com.enterprise.ai.runtime.cache;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.model.ChatOutcome;
import com.enterprise.ai.runtime.common.spi.ResponseCache;
import reactor.core.publisher.Mono;

/**
 * A response cache that never hits.
 *
 * <p>Preferable to making the cache an {@code Optional} dependency of the
 * pipeline. A null check repeated at every call site is a null check that will
 * eventually be forgotten at one of them; a null object cannot be.
 */
public class NoOpResponseCache implements ResponseCache {

    @Override
    public Mono<ChatOutcome> lookup(ExecutionContext context) {
        return Mono.empty();
    }

    @Override
    public Mono<Void> store(ExecutionContext context, ChatOutcome outcome) {
        return Mono.empty();
    }

    @Override
    public String key(ExecutionContext context) {
        return "disabled";
    }
}
