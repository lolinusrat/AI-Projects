package com.enterprise.ai.runtime.common.spi;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.prompt.PromptDefinition;
import reactor.core.publisher.Mono;

/**
 * Resolves a prompt reference to the approved version that will actually run.
 *
 * <p>Named for what it does, not for what it talks to. It reads the runtime
 * configuration cache in-process; calling it a {@code PromptRegistryClient}
 * would imply a network hop, a timeout and a retry policy it does not have and
 * must not acquire.
 *
 * <p>Returns {@code Mono} despite the underlying read being synchronous, because
 * it sits on the pipeline and every stage has the same shape. An implementation
 * that later needs to fetch on a cache miss can do so without changing this
 * signature or any caller.
 */
@FunctionalInterface
public interface PromptResolver {

    /**
     * @param context the request in flight
     * @return the approved definition, or {@link PromptDefinition#inline} when the
     *         caller supplied literal text
     * @throws com.enterprise.ai.runtime.common.exception.PromptNotFoundException
     *         signalled through the {@code Mono} when no approved version exists
     */
    Mono<PromptDefinition> resolve(ExecutionContext context);
}
