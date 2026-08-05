package com.enterprise.ai.runtime.common.spi;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.model.ChatOutcome;
import reactor.core.publisher.Mono;

/**
 * Serves a previously computed answer instead of paying for it again.
 *
 * <p>The value is obvious; the danger is the key. A cache keyed on prompt text
 * alone will serve one tenant's answer to another, serve a stale answer after a
 * prompt is revised, and serve an unaugmented answer after the corpus is
 * re-indexed. The key must include the resolved prompt version, the model
 * profile, the variables and a fingerprint of the retrieved set — every input
 * that could change the answer.
 *
 * @see #key(ExecutionContext)
 */
public interface ResponseCache {

    /**
     * Looks up a cached answer.
     *
     * @param context a request whose prompt has been composed
     * @return the cached outcome, or empty on a miss
     */
    Mono<ChatOutcome> lookup(ExecutionContext context);

    /**
     * Stores an answer.
     *
     * <p>Must not fail the request. A cache that cannot be written is a
     * performance problem, not a correctness one.
     */
    Mono<Void> store(ExecutionContext context, ChatOutcome outcome);

    /**
     * The cache key for a request.
     *
     * <p>Exposed on the interface rather than hidden in the implementation so it
     * can be asserted on directly in tests. Cache-key bugs are silent — they
     * produce a plausible answer to the wrong question — and the only reliable
     * defence is a test that pins exactly which inputs change the key.
     */
    String key(ExecutionContext context);
}
