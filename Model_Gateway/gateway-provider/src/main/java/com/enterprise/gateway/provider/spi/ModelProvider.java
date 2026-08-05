package com.enterprise.gateway.provider.spi;

import com.enterprise.gateway.capabilities.ProviderCapabilities;
import com.enterprise.gateway.common.error.CapabilityNotSupportedException;
import com.enterprise.gateway.common.model.ChatResponse;
import com.enterprise.gateway.common.model.EmbeddingResponse;
import com.enterprise.gateway.common.model.ProviderHealth;
import com.enterprise.gateway.common.model.StreamChunk;
import com.enterprise.gateway.common.model.ToolResponse;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import java.util.List;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The contract every provider adapter implements. The only interface in the
 * platform that a vendor integration has to satisfy.
 *
 * <p>Onboarding a provider means implementing this and registering the bean.
 * Nothing else in the gateway changes: routing, admission, rate limiting,
 * accounting, health and observability all operate on this interface and have
 * no knowledge of which vendor is behind it.
 *
 * <h2>Why these methods return publishers</h2>
 *
 * <p>The obvious signature — {@code ChatResponse chat(...)} — cannot be used
 * here. This is a WebFlux service, and a blocking call on the request path
 * parks an event-loop thread for the entire duration of a model generation,
 * which is seconds. With a small fixed pool of event loops, a handful of
 * concurrent generations stalls every other request on the same threads,
 * including the ones that would have been served from a healthy provider. The
 * choice is between {@code Mono} in this interface and a hidden
 * {@code .block()} inside seven adapters; returning a publisher makes the
 * asynchrony explicit and keeps back-pressure intact through to streaming.
 *
 * <h2>What an implementation must guarantee</h2>
 *
 * <ul>
 *   <li><strong>Translate every error.</strong> No vendor exception, status code
 *       or error body may escape. Everything becomes a
 *       {@link com.enterprise.gateway.common.error.GatewayException} subtype —
 *       that translation is the adapter's most important job, because it is
 *       where vendor knowledge stops.
 *   <li><strong>Normalise usage.</strong> Populate {@link com.enterprise.gateway.common.model.TokenUsage}
 *       to that record's invariants, not to the vendor's field names.
 *   <li><strong>Emit the documented stream shape.</strong> One
 *       {@code MESSAGE_START}, then deltas, then exactly one terminal event.
 *   <li><strong>Stay stateless.</strong> One instance serves every deployment of
 *       its provider concurrently; per-call state belongs in {@link ProviderCall}.
 *   <li><strong>Price nothing.</strong> Cost is the catalog's job, applied downstream.
 * </ul>
 */
public interface ModelProvider {

    /** Stable identifier, matching {@link ProviderDeployment#providerId()}, e.g. {@code anthropic}. */
    String providerId();

    /** What this adapter has implemented — not what the vendor offers. */
    ProviderCapabilities capabilities();

    /**
     * Executes a blocking-style completion.
     *
     * @return the normalised response; the Mono errors with a
     *         {@link com.enterprise.gateway.common.error.GatewayException} subtype
     */
    Mono<ChatResponse> chat(ProviderCall call);

    /**
     * Executes a streamed completion.
     *
     * <p>The returned Flux must emit the event sequence documented on
     * {@link StreamChunk} and must not emit an error signal for a provider
     * failure that occurs mid-stream — by then the caller has already received
     * text, and an error signal would discard it. Emit
     * {@link StreamChunk.Type#ERROR} instead. Failures <em>before</em> the first
     * chunk are ordinary error signals, since nothing has been delivered yet
     * and the router can still fail over.
     */
    Flux<StreamChunk> stream(ProviderCall call);

    /**
     * Produces embeddings.
     *
     * <p>Defaults to rejecting: most chat adapters have no embedding endpoint,
     * and a default that silently returned zero vectors would be far worse than
     * one that says so.
     */
    default Mono<EmbeddingResponse> embeddings(EmbeddingCall call) {
        return Mono.error(new CapabilityNotSupportedException(call.model(), List.of("embeddings")));
    }

    /**
     * Runs a tool-selection request.
     *
     * <p>Defaulted, and adapters should leave it alone. A tool request is a chat
     * request with tools attached, so implementing it separately would give each
     * adapter a second, less-tested path to the same endpoint — and the two
     * would drift.
     */
    default Mono<ToolResponse> tools(ProviderCall call) {
        return chat(call).map(response -> new ToolResponse(
                call.request().requestId(),
                response.toolCalls(),
                response.text(),
                response.finishReason(),
                response.providerId(),
                response.model(),
                response.usage(),
                null,
                response.latency()));
    }

    /**
     * Actively probes a deployment's liveness.
     *
     * <p>Defaults to optimistic. That is the right default rather than a
     * cop-out: the gateway's primary health signal is the outcome of real
     * traffic, which is strictly better evidence than a synthetic probe, and a
     * provider with no cheap liveness endpoint should not be forced to spend a
     * model invocation to answer this. Adapters override it only where the
     * vendor offers something cheap, such as a model listing.
     *
     * @see com.enterprise.gateway.common.model.ProviderHealth
     */
    default Mono<ProviderHealth> probe(ProviderDeployment deployment) {
        return Mono.just(ProviderHealth.unknown(providerId(), deployment.deploymentId()));
    }
}
