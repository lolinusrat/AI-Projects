package com.enterprise.gateway.provider.gemini;

import com.enterprise.gateway.capabilities.Capability;
import com.enterprise.gateway.capabilities.ProviderCapabilities;
import com.enterprise.gateway.common.error.ProviderMappingException;
import com.enterprise.gateway.common.model.ChatResponse;
import com.enterprise.gateway.common.model.EmbeddingResponse;
import com.enterprise.gateway.common.model.FinishReason;
import com.enterprise.gateway.common.model.StreamChunk;
import com.enterprise.gateway.common.model.TokenUsage;
import com.enterprise.gateway.provider.http.HttpModelProvider;
import com.enterprise.gateway.provider.http.ProviderWebClients;
import com.enterprise.gateway.provider.spi.EmbeddingCall;
import com.enterprise.gateway.provider.spi.ProviderCall;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The Google Gemini adapter.
 *
 * <p>Configured with a base URL of {@code https://generativelanguage.googleapis.com}
 * and an {@code api-key} credential in the {@code x-goog-api-key} header.
 *
 * <p>Unlike the other HTTP adapters, the model name appears in the <em>path</em>
 * rather than the body, and blocking and streaming are different endpoints on
 * the same resource.
 */
public class GeminiProvider extends HttpModelProvider {

    /** Provider id, matching {@code providerId} on a deployment. */
    public static final String PROVIDER_ID = "gemini";

    private final GeminiRequestMapper requestMapper;
    private final GeminiResponseMapper responseMapper;

    public GeminiProvider(ProviderWebClients webClients, ObjectMapper objectMapper) {
        super(webClients, objectMapper);
        this.requestMapper = new GeminiRequestMapper(PROVIDER_ID, objectMapper);
        this.responseMapper = new GeminiResponseMapper(PROVIDER_ID);
    }

    @Override
    public String providerId() {
        return PROVIDER_ID;
    }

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
                Capability.AUDIO_INPUT,
                Capability.REASONING,
                Capability.PROMPT_CACHING,
                Capability.SYSTEM_PROMPT,
                Capability.STOP_SEQUENCES,
                Capability.SEED),
                "gemini-generate-content");
    }

    @Override
    public Mono<ChatResponse> chat(ProviderCall call) {
        GeminiWire.GenerateRequest body = requestMapper.toGenerateRequest(call);
        String path = GeminiWire.GENERATE_PATH.formatted(call.model());
        long startedAt = System.nanoTime();

        return postJson(call.deployment(), call.credential(), path,
                body, GeminiWire.GenerateResponse.class)
                .map(response -> responseMapper.toChatResponse(response, call.model(), elapsed(startedAt)));
    }

    @Override
    public Flux<StreamChunk> stream(ProviderCall call) {
        GeminiWire.GenerateRequest body = requestMapper.toGenerateRequest(call);
        String path = GeminiWire.STREAM_PATH.formatted(call.model());

        AtomicReference<TokenUsage> usage = new AtomicReference<>(TokenUsage.ZERO);
        AtomicReference<FinishReason> finishReason = new AtomicReference<>(FinishReason.UNKNOWN);

        Flux<StreamChunk> events = postSse(call.deployment(), call.credential(), path, body)
                .filter(event -> event.data() != null && !event.data().isBlank())
                .concatMap(event -> {
                    GeminiWire.GenerateResponse frame = parseFrame(event.data());
                    if (frame.usageMetadata() != null) {
                        // Gemini repeats cumulative usage on every frame, so the last one
                        // wins rather than being summed.
                        usage.set(responseMapper.toUsage(frame.usageMetadata()));
                    }
                    FinishReason reason = responseMapper.terminalReason(frame);
                    if (reason != null) {
                        finishReason.set(reason);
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
        String qualifiedModel = "models/" + call.model();
        List<GeminiWire.EmbedRequest> requests = new ArrayList<>();
        for (String input : call.request().inputs()) {
            requests.add(new GeminiWire.EmbedRequest(qualifiedModel,
                    new GeminiWire.Content(null, List.of(GeminiWire.Part.text(input))),
                    call.request().dimensions()));
        }
        String path = GeminiWire.EMBED_PATH.formatted(call.model());
        long startedAt = System.nanoTime();

        return postJson(call.deployment(), call.credential(), path,
                new GeminiWire.BatchEmbedRequest(requests), GeminiWire.BatchEmbedResponse.class)
                .map(response -> {
                    if (response == null || response.embeddings() == null) {
                        throw ProviderMappingException.response(PROVIDER_ID,
                                "embedding response carried no vectors", null);
                    }
                    List<float[]> vectors = response.embeddings().stream()
                            .map(embedding -> embedding.values() == null ? new float[0] : embedding.values())
                            .toList();
                    return new EmbeddingResponse(call.request().requestId(), vectors,
                            call.request().modelProfile(), PROVIDER_ID, call.model(),
                            // This endpoint reports no usage at all; TokenMeter estimates it.
                            TokenUsage.ZERO, null, elapsed(startedAt));
                });
    }

    private GeminiWire.GenerateResponse parseFrame(String data) {
        try {
            return objectMapper.readValue(data, GeminiWire.GenerateResponse.class);
        } catch (Exception e) {
            throw ProviderMappingException.response(PROVIDER_ID, "malformed streaming frame", e);
        }
    }

    private static Duration elapsed(long startedAtNanos) {
        return Duration.ofNanos(System.nanoTime() - startedAtNanos);
    }
}
