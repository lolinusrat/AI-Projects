package com.enterprise.ai.api;

import reactor.core.publisher.Flux;

/**
 * The single entry point application teams use instead of calling OpenAI,
 * Anthropic, Gemini or any other vendor SDK directly.
 *
 * <p>The SDK is a <em>client library</em>, not an inference stack. It does not
 * hold vendor credentials, choose models, store prompts, evaluate policy or run
 * guardrails, and it speaks no provider's wire format. It submits an intent to
 * the Enterprise AI Runtime Service, which executes prompt resolution,
 * retrieval, guardrails, budget and routing against configuration owned by the
 * platform's control plane, then delegates model execution to the Model
 * Gateway. What the SDK owns is everything on the application side of that
 * boundary:
 *
 * <ul>
 *   <li>identity and trace propagation on every call</li>
 *   <li>authentication against the runtime service</li>
 *   <li>retry, timeout and circuit breaking</li>
 *   <li>uniform error mapping, so callers catch one exception hierarchy</li>
 *   <li>streaming, structured output binding, metrics and cost capture</li>
 * </ul>
 *
 * <p>Implementations are thread-safe and intended to be injected as singletons.
 */
public interface EnterpriseAIClient {

    /**
     * Submits a request and blocks until the full response is available.
     *
     * @param request what to ask for; only a prompt or prompt id is required
     * @return the model output plus the governance metadata the platform recorded
     * @throws com.enterprise.ai.api.exception.EnterpriseAIException if the request cannot be completed
     */
    ChatResponse chat(ChatRequest request);

    /**
     * Convenience overload for a bare prompt.
     *
     * @param prompt literal prompt text
     * @return the model output plus governance metadata
     */
    default ChatResponse chat(String prompt) {
        return chat(ChatRequest.of(prompt));
    }

    /**
     * Submits a request and returns the response incrementally.
     *
     * <p>The returned {@link Flux} is cold: nothing is sent until it is
     * subscribed to. The stream ends with a terminal chunk carrying token usage,
     * so cost is captured for streamed calls exactly as it is for blocking ones.
     *
     * @param request what to ask for
     * @return incremental chunks, terminated by a chunk carrying usage
     */
    Flux<StreamChunk> stream(ChatRequest request);

    /**
     * Submits a request and binds the JSON response to {@code responseType}.
     *
     * <p>The schema is derived from the type and sent to the runtime service, so
     * the platform can constrain generation natively where the underlying model
     * supports it rather than hoping the model complies.
     *
     * @param request      what to ask for
     * @param responseType the type to bind and validate against
     * @param <T>          bound response type
     * @return the parsed object
     * @throws com.enterprise.ai.api.exception.StructuredOutputException if the output does not conform
     */
    default <T> T chat(ChatRequest request, Class<T> responseType) {
        return chat(request.toBuilder().responseType(responseType).build()).structuredAs(responseType);
    }
}
