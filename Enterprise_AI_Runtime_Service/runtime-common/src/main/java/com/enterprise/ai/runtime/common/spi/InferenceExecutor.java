package com.enterprise.ai.runtime.common.spi;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.inference.InferenceResult;
import com.enterprise.ai.runtime.common.model.StreamChunk;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The seam between the orchestrator and the Model Gateway.
 *
 * <p>The orchestrator deliberately does not call {@code ModelGatewayClient}
 * itself. Fronting the client with this interface gives one place behind which
 * blocking, streaming, batch, tool-calling and agent inference can each be added
 * without the orchestrator changing shape — and one place to apply the retry,
 * timeout and fallback semantics the routing policy asks for.
 *
 * <p>Implementations never speak a provider's wire format. There is exactly one
 * protocol on the other side of this interface, and it is the gateway's.
 */
public interface InferenceExecutor {

    /**
     * Executes one blocking inference call.
     *
     * @param context a request that has passed every pre-inference stage
     * @return the gateway's result
     * @throws com.enterprise.ai.runtime.common.exception.InferenceException
     *         signalled through the {@code Mono}
     */
    Mono<InferenceResult> execute(ExecutionContext context);

    /**
     * Executes one streaming inference call.
     *
     * <p>The returned flux ends with exactly one {@link StreamChunk.Terminal}
     * carrying usage and cost. Cancelling the subscription must propagate to the
     * gateway and release the connection — a cancelled stream that keeps
     * generating is still being billed, and that bill arrives with nothing to
     * attribute it to.
     *
     * @param context a request that has passed every pre-inference stage
     * @return cold flux of chunks
     */
    Flux<StreamChunk> stream(ExecutionContext context);
}
