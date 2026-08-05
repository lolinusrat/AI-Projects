package com.enterprise.gateway.provider.ollama;

import com.enterprise.gateway.capabilities.Capability;
import com.enterprise.gateway.capabilities.ProviderCapabilities;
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
import com.enterprise.gateway.provider.spi.EmbeddingCall;
import com.enterprise.gateway.provider.spi.ProviderCall;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The Ollama adapter, for self-hosted models.
 *
 * <p>Configured with a base URL such as {@code http://ollama.internal:11434} and
 * usually no credential — the network boundary is the control.
 *
 * <p>Streaming is newline-delimited JSON rather than SSE, which is the one place
 * this adapter diverges structurally from the others.
 */
public class OllamaProvider extends HttpModelProvider {

    /** Provider id, matching {@code providerId} on a deployment. */
    public static final String PROVIDER_ID = "ollama";

    private final OllamaRequestMapper requestMapper;
    private final OllamaResponseMapper responseMapper;

    public OllamaProvider(ProviderWebClients webClients, ObjectMapper objectMapper) {
        super(webClients, objectMapper);
        this.requestMapper = new OllamaRequestMapper(PROVIDER_ID, objectMapper);
        this.responseMapper = new OllamaResponseMapper(PROVIDER_ID);
    }

    @Override
    public String providerId() {
        return PROVIDER_ID;
    }

    /**
     * What this adapter supports.
     *
     * <p>No prompt caching: Ollama's KV cache is a latency optimisation with no
     * billing dimension, and reporting cached tokens would imply a discount that
     * does not exist on a self-hosted deployment. Tool calling and vision depend
     * on the model being served, so they are declared here and narrowed per
     * model by the catalog.
     */
    @Override
    public ProviderCapabilities capabilities() {
        return new ProviderCapabilities(PROVIDER_ID, EnumSet.of(
                Capability.CHAT,
                Capability.STREAMING,
                Capability.EMBEDDINGS,
                Capability.TOOL_CALLING,
                Capability.JSON_MODE,
                Capability.JSON_SCHEMA,
                Capability.VISION,
                Capability.SYSTEM_PROMPT,
                Capability.STOP_SEQUENCES,
                Capability.SEED),
                "ollama-chat");
    }

    @Override
    public Mono<ChatResponse> chat(ProviderCall call) {
        OllamaWire.ChatRequest body = requestMapper.toChatRequest(call, false);
        long startedAt = System.nanoTime();

        return postJson(call.deployment(), call.credential(), OllamaWire.CHAT_PATH,
                body, OllamaWire.ChatResponse.class)
                .map(response -> responseMapper.toChatResponse(response, call.model(), elapsed(startedAt)));
    }

    @Override
    public Flux<StreamChunk> stream(ProviderCall call) {
        OllamaWire.ChatRequest body = requestMapper.toChatRequest(call, true);

        AtomicReference<TokenUsage> usage = new AtomicReference<>(TokenUsage.ZERO);
        AtomicReference<FinishReason> finishReason = new AtomicReference<>(FinishReason.UNKNOWN);

        Flux<StreamChunk> events = postNdjson(call.deployment(), call.credential(),
                OllamaWire.CHAT_PATH, body)
                .concatMap(line -> {
                    OllamaWire.ChatResponse frame = parseFrame(line);
                    if (frame.isDone()) {
                        // The final frame carries the token counts and the stop reason,
                        // and its message content is empty.
                        usage.set(responseMapper.toUsage(frame));
                        finishReason.set(responseMapper.toFinishReason(frame.done_reason(), true));
                    }
                    return Flux.fromIterable(responseMapper.toStreamEvents(frame));
                });

        return Flux.concat(
                Flux.just(StreamChunk.start(PROVIDER_ID, call.model())),
                events,
                Flux.defer(() -> Flux.just(StreamChunk.complete(usage.get(), null, finishReason.get()))));
    }

    @Override
    public Mono<EmbeddingResponse> embeddings(EmbeddingCall call) {
        OllamaWire.EmbedRequest body = new OllamaWire.EmbedRequest(call.model(), call.request().inputs());
        long startedAt = System.nanoTime();

        return postJson(call.deployment(), call.credential(), OllamaWire.EMBED_PATH,
                body, OllamaWire.EmbedResponse.class)
                .map(response -> {
                    if (response == null || response.embeddings() == null) {
                        throw ProviderMappingException.response(PROVIDER_ID,
                                "embedding response carried no vectors", null);
                    }
                    return new EmbeddingResponse(call.request().requestId(),
                            List.copyOf(response.embeddings()),
                            call.request().modelProfile(), PROVIDER_ID,
                            response.model() == null ? call.model() : response.model(),
                            TokenUsage.of(response.prompt_eval_count() == null
                                    ? 0 : response.prompt_eval_count(), 0),
                            null, elapsed(startedAt));
                });
    }

    /**
     * Probes by listing locally pulled models.
     *
     * <p>More informative than a bare liveness check on a self-hosted deployment:
     * an Ollama server that is up but has not pulled the model a profile routes
     * to will fail every request, and this is the endpoint that would show it.
     */
    @Override
    public Mono<ProviderHealth> probe(ProviderDeployment deployment) {
        return getJson(deployment, com.enterprise.gateway.auth.VendorCredential.NoCredential.INSTANCE,
                OllamaWire.TAGS_PATH,
                new org.springframework.core.ParameterizedTypeReference<OllamaWire.TagList>() { })
                .map(tags -> ProviderHealth.unknown(PROVIDER_ID, deployment.deploymentId()))
                .onErrorResume(error -> Mono.just(ProviderHealth.offline(
                        PROVIDER_ID, deployment.deploymentId(), error.getMessage())));
    }

    private OllamaWire.ChatResponse parseFrame(String line) {
        try {
            return objectMapper.readValue(line, OllamaWire.ChatResponse.class);
        } catch (Exception e) {
            throw ProviderMappingException.response(PROVIDER_ID, "malformed NDJSON frame", e);
        }
    }

    private static Duration elapsed(long startedAtNanos) {
        return Duration.ofNanos(System.nanoTime() - startedAtNanos);
    }
}
