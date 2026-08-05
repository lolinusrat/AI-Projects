package com.enterprise.ai.runtime.common.spi;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.prompt.ComposedPrompt;
import reactor.core.publisher.Mono;

/**
 * Builds the final prompt from the approved template, the caller's variables,
 * retrieved context and conversation history.
 *
 * <p><strong>Never modifies user messages.</strong> Not as a style preference —
 * as the property the rest of the safety story rests on. If composition may
 * rewrite user text, then the text a guardrail inspected is not the text the
 * model saw, and an audit record of "what was sent" stops being true. Framing is
 * added around user content; it is never edited into it.
 */
@FunctionalInterface
public interface PromptComposer {

    /**
     * @param context a request whose prompt, policies and retrieved context have been resolved
     * @return the composed prompt, ready for the gateway
     */
    Mono<ComposedPrompt> compose(ExecutionContext context);
}
