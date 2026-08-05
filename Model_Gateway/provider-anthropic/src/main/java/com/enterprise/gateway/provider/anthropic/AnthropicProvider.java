package com.enterprise.gateway.provider.anthropic;

import com.enterprise.gateway.auth.VendorCredential;
import com.enterprise.gateway.capabilities.Capability;
import com.enterprise.gateway.capabilities.ProviderCapabilities;
import com.enterprise.gateway.common.error.ProviderMappingException;
import com.enterprise.gateway.common.model.ChatResponse;
import com.enterprise.gateway.common.model.FinishReason;
import com.enterprise.gateway.common.model.ResponseFormat;
import com.enterprise.gateway.common.model.StreamChunk;
import com.enterprise.gateway.common.model.TokenUsage;
import com.enterprise.gateway.provider.http.HttpModelProvider;
import com.enterprise.gateway.provider.http.ProviderWebClients;
import com.enterprise.gateway.provider.spi.ProviderCall;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.EnumSet;
import java.util.concurrent.atomic.AtomicReference;
import org.springframework.http.HttpHeaders;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The Anthropic adapter, speaking the Messages API.
 *
 * <p>Configured with a base URL of {@code https://api.anthropic.com} and an
 * {@code api-key} credential in the {@code x-api-key} header.
 */
public class AnthropicProvider extends HttpModelProvider {

    /** Provider id, matching {@code providerId} on a deployment. */
    public static final String PROVIDER_ID = "anthropic";

    private final AnthropicRequestMapper requestMapper;
    private final AnthropicResponseMapper responseMapper;

    public AnthropicProvider(ProviderWebClients webClients, ObjectMapper objectMapper) {
        super(webClients, objectMapper);
        this.requestMapper = new AnthropicRequestMapper(PROVIDER_ID, objectMapper);
        this.responseMapper = new AnthropicResponseMapper(PROVIDER_ID);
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
                Capability.TOOL_CALLING,
                Capability.PARALLEL_TOOL_CALLS,
                // Emulated through a forced tool call, not native. Declared because
                // the emulation is complete and invisible to the caller.
                Capability.JSON_SCHEMA,
                Capability.VISION,
                Capability.REASONING,
                Capability.PROMPT_CACHING,
                Capability.SYSTEM_PROMPT,
                Capability.STOP_SEQUENCES),
                "anthropic-messages");
    }

    /**
     * Adds the mandatory version header alongside the credential.
     *
     * <p>Anthropic rejects any request without {@code anthropic-version}, and
     * pinning it in the adapter rather than in configuration is deliberate: the
     * value declares which response shape this code was written to parse, so it
     * belongs with the parser and should change only when the mapping does.
     */
    @Override
    protected void applyCredential(HttpHeaders headers, VendorCredential credential) {
        super.applyCredential(headers, credential);
        headers.set(AnthropicWire.VERSION_HEADER, AnthropicWire.API_VERSION);
    }

    @Override
    public Mono<ChatResponse> chat(ProviderCall call) {
        boolean structured = call.request().responseFormat().kind() == ResponseFormat.Kind.JSON_SCHEMA;
        AnthropicWire.MessageRequest body = requestMapper.toMessageRequest(call, false);
        long startedAt = System.nanoTime();

        return postJson(call.deployment(), call.credential(), AnthropicWire.MESSAGES_PATH,
                body, AnthropicWire.MessageResponse.class)
                .map(response -> responseMapper.toChatResponse(
                        response, call.model(), elapsed(startedAt), structured));
    }

    /**
     * Streams a completion, normalising Anthropic's named events.
     *
     * <p>Input tokens arrive on {@code message_start} and output tokens on
     * {@code message_delta}, so neither event alone carries a complete usage
     * record. They are merged here and reported once on the terminal chunk.
     */
    @Override
    public Flux<StreamChunk> stream(ProviderCall call) {
        AnthropicWire.MessageRequest body = requestMapper.toMessageRequest(call, true);

        AtomicReference<TokenUsage> usage = new AtomicReference<>(TokenUsage.ZERO);
        AtomicReference<FinishReason> finishReason = new AtomicReference<>(FinishReason.UNKNOWN);

        Flux<StreamChunk> events = postSse(call.deployment(), call.credential(),
                AnthropicWire.MESSAGES_PATH, body)
                .filter(event -> event.data() != null && !event.data().isBlank())
                .concatMap(event -> {
                    AnthropicWire.StreamEvent parsed = parseEvent(event.data());
                    String type = parsed.type() == null ? event.event() : parsed.type();
                    return Flux.fromIterable(toChunks(parsed, type, usage, finishReason));
                });

        return Flux.concat(
                Flux.just(StreamChunk.start(PROVIDER_ID, call.model())),
                events,
                Flux.defer(() -> Flux.just(StreamChunk.complete(usage.get(), null, finishReason.get()))));
    }

    private java.util.List<StreamChunk> toChunks(AnthropicWire.StreamEvent event, String type,
                                                 AtomicReference<TokenUsage> usage,
                                                 AtomicReference<FinishReason> finishReason) {
        if (type == null) {
            return java.util.List.of();
        }
        switch (type) {
            case AnthropicWire.Events.MESSAGE_START -> {
                if (event.message() != null) {
                    usage.set(responseMapper.toUsage(event.message().usage()));
                }
            }
            case AnthropicWire.Events.CONTENT_BLOCK_START -> {
                AnthropicWire.ContentBlock block = event.content_block();
                if (block != null && "tool_use".equals(block.type())) {
                    // The opening frame of a tool call carries its id and name; the
                    // arguments follow as partial JSON on later delta events.
                    return java.util.List.of(StreamChunk.toolCall(new StreamChunk.ToolCallDelta(
                            event.index() == null ? 0 : event.index(),
                            block.id(), block.name(), null)));
                }
            }
            case AnthropicWire.Events.CONTENT_BLOCK_DELTA -> {
                AnthropicWire.Delta delta = event.delta();
                if (delta == null) {
                    return java.util.List.of();
                }
                if (delta.text() != null && !delta.text().isEmpty()) {
                    return java.util.List.of(StreamChunk.text(delta.text()));
                }
                if (delta.partial_json() != null) {
                    return java.util.List.of(StreamChunk.toolCall(new StreamChunk.ToolCallDelta(
                            event.index() == null ? 0 : event.index(),
                            null, null, delta.partial_json())));
                }
            }
            case AnthropicWire.Events.MESSAGE_DELTA -> {
                if (event.delta() != null && event.delta().stop_reason() != null) {
                    finishReason.set(responseMapper.toFinishReason(event.delta().stop_reason()));
                }
                if (event.usage() != null) {
                    // Output tokens only. Merged with the input count captured at
                    // message_start rather than replacing it.
                    TokenUsage current = usage.get();
                    TokenUsage tail = responseMapper.toUsage(event.usage());
                    usage.set(new TokenUsage(current.inputTokens(),
                            Math.max(tail.outputTokens(), current.outputTokens()),
                            current.cachedInputTokens(), current.cacheWriteTokens(), 0));
                }
            }
            case AnthropicWire.Events.ERROR -> {
                String message = event.error() == null ? "provider reported a stream error"
                        : event.error().message();
                return java.util.List.of(StreamChunk.error("provider_error", message));
            }
            default -> {
                // ping, content_block_stop, message_stop: framing with nothing to report.
            }
        }
        return java.util.List.of();
    }

    private AnthropicWire.StreamEvent parseEvent(String data) {
        try {
            return objectMapper.readValue(data, AnthropicWire.StreamEvent.class);
        } catch (Exception e) {
            throw ProviderMappingException.response(PROVIDER_ID, "malformed streaming event", e);
        }
    }

    private static Duration elapsed(long startedAtNanos) {
        return Duration.ofNanos(System.nanoTime() - startedAtNanos);
    }
}
