package com.enterprise.gateway.provider.openai;

import com.enterprise.gateway.common.error.ProviderMappingException;
import com.enterprise.gateway.common.model.ChatResponse;
import com.enterprise.gateway.common.model.EmbeddingResponse;
import com.enterprise.gateway.common.model.FinishReason;
import com.enterprise.gateway.common.model.ProviderHealth;
import com.enterprise.gateway.common.model.StreamChunk;
import com.enterprise.gateway.common.model.TokenUsage;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import com.enterprise.gateway.provider.http.HttpModelProvider;
import com.enterprise.gateway.provider.http.ProviderWebClients;
import com.enterprise.gateway.provider.http.StreamDecoders;
import com.enterprise.gateway.provider.spi.EmbeddingCall;
import com.enterprise.gateway.provider.spi.ProviderCall;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicReference;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Everything three adapters share: OpenAI, Azure OpenAI and vLLM.
 *
 * <p>All three speak the chat-completions format, and the only real differences
 * are how a request is addressed and how it is authenticated. Factoring the
 * mapping here rather than copying it three times means a tool-call fix or a
 * usage-accounting correction lands in all of them, and that the self-hosted
 * path is exercised by the same code the vendor path uses.
 *
 * <p>Subclasses supply the endpoint paths and their capability declaration.
 * They do not touch the mapping.
 */
public abstract class OpenAICompatibleProvider extends HttpModelProvider {

    protected final OpenAIRequestMapper requestMapper;
    protected final OpenAIResponseMapper responseMapper;

    protected OpenAICompatibleProvider(ProviderWebClients webClients, ObjectMapper objectMapper) {
        super(webClients, objectMapper);
        this.requestMapper = new OpenAIRequestMapper(providerId());
        this.responseMapper = new OpenAIResponseMapper(providerId());
    }

    /** Where chat completions live on this deployment. */
    protected String chatPath(ProviderCall call) {
        return OpenAIWire.CHAT_PATH;
    }

    /** Where embeddings live on this deployment. */
    protected String embeddingsPath(EmbeddingCall call) {
        return OpenAIWire.EMBEDDINGS_PATH;
    }

    /** Where the model listing lives, used by the liveness probe. */
    protected String modelsPath(ProviderDeployment deployment) {
        return OpenAIWire.MODELS_PATH;
    }

    @Override
    public Mono<ChatResponse> chat(ProviderCall call) {
        OpenAIWire.ChatRequest body = requestMapper.toChatRequest(call, false);
        long startedAt = System.nanoTime();

        return postJson(call.deployment(), call.credential(), chatPath(call),
                body, OpenAIWire.ChatResponse.class)
                .map(response -> responseMapper.toChatResponse(response, call.model(), elapsed(startedAt)));
    }

    @Override
    public Flux<StreamChunk> stream(ProviderCall call) {
        OpenAIWire.ChatRequest body = requestMapper.toChatRequest(call, true);

        // Usage and the finish reason arrive on late frames, after the text is
        // already delivered. They are held here and emitted on the terminal event,
        // so a consumer sees one accounting record rather than having to watch for
        // whichever frame happened to carry it.
        AtomicReference<TokenUsage> usage = new AtomicReference<>(TokenUsage.ZERO);
        AtomicReference<FinishReason> finishReason = new AtomicReference<>(FinishReason.UNKNOWN);

        Flux<StreamChunk> events = postSse(call.deployment(), call.credential(), chatPath(call), body)
                .filter(event -> event.data() != null && !StreamDecoders.isDone(event.data()))
                .concatMap(event -> {
                    OpenAIWire.ChatChunk chunk = parseChunk(event.data());
                    if (chunk.usage() != null) {
                        usage.set(responseMapper.toUsage(chunk.usage()));
                    }
                    FinishReason reason = responseMapper.terminalReason(chunk);
                    if (reason != null) {
                        finishReason.set(reason);
                    }
                    return Flux.fromIterable(responseMapper.toStreamEvents(chunk));
                });

        return Flux.concat(
                Flux.just(StreamChunk.start(providerId(), call.model())),
                events,
                // Deferred so it reads the accumulators after the stream has drained
                // rather than capturing their values when the pipeline was assembled.
                Flux.defer(() -> Flux.just(StreamChunk.complete(usage.get(), null, finishReason.get()))));
    }

    @Override
    public Mono<EmbeddingResponse> embeddings(EmbeddingCall call) {
        OpenAIWire.EmbeddingRequest body = requestMapper.toEmbeddingRequest(
                call.model(), call.request().inputs(), call.request().dimensions());
        long startedAt = System.nanoTime();

        return postJson(call.deployment(), call.credential(), embeddingsPath(call),
                body, OpenAIWire.EmbeddingResponse.class)
                .map(response -> responseMapper.toEmbeddingResponse(response,
                        call.request().requestId(), call.request().modelProfile(),
                        call.model(), elapsed(startedAt)));
    }

    /**
     * Lists models as a liveness check.
     *
     * <p>Cheap, unmetered and exercises the same credential and network path a
     * real request would — which is what makes it a useful probe rather than a
     * ping that proves only that a load balancer is up.
     */
    @Override
    public Mono<ProviderHealth> probe(ProviderDeployment deployment) {
        return getJson(deployment, com.enterprise.gateway.auth.VendorCredential.NoCredential.INSTANCE,
                modelsPath(deployment),
                new org.springframework.core.ParameterizedTypeReference<OpenAIWire.ModelList>() { })
                .map(list -> ProviderHealth.unknown(providerId(), deployment.deploymentId()))
                .onErrorResume(error -> Mono.just(ProviderHealth.offline(
                        providerId(), deployment.deploymentId(), error.getMessage())));
    }

    private OpenAIWire.ChatChunk parseChunk(String data) {
        try {
            return objectMapper.readValue(data, OpenAIWire.ChatChunk.class);
        } catch (Exception e) {
            throw ProviderMappingException.response(providerId(), "malformed streaming frame", e);
        }
    }

    protected static Duration elapsed(long startedAtNanos) {
        return Duration.ofNanos(System.nanoTime() - startedAtNanos);
    }
}
