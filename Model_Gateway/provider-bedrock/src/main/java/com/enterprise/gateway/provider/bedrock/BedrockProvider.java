package com.enterprise.gateway.provider.bedrock;

import com.enterprise.gateway.capabilities.Capability;
import com.enterprise.gateway.capabilities.ProviderCapabilities;
import com.enterprise.gateway.common.error.AuthenticationException;
import com.enterprise.gateway.common.error.GatewayException;
import com.enterprise.gateway.common.error.ProviderErrorException;
import com.enterprise.gateway.common.error.ProviderRateLimitedException;
import com.enterprise.gateway.common.error.ProviderTimeoutException;
import com.enterprise.gateway.common.model.ChatResponse;
import com.enterprise.gateway.common.model.FinishReason;
import com.enterprise.gateway.common.model.StreamChunk;
import com.enterprise.gateway.common.model.TokenUsage;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import com.enterprise.gateway.provider.spi.ModelProvider;
import com.enterprise.gateway.provider.spi.ProviderCall;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.EnumSet;
import java.util.concurrent.atomic.AtomicReference;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;
import software.amazon.awssdk.services.bedrockruntime.model.BedrockRuntimeException;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseStreamResponseHandler;
import software.amazon.awssdk.services.bedrockruntime.model.ModelNotReadyException;
import software.amazon.awssdk.services.bedrockruntime.model.ModelTimeoutException;
import software.amazon.awssdk.services.bedrockruntime.model.ThrottlingException;
import software.amazon.awssdk.services.bedrockruntime.model.ValidationException;

/**
 * The Amazon Bedrock adapter, speaking the Converse API.
 *
 * <p>The only adapter that is not HTTP from the gateway's point of view: SigV4
 * signs over the request body, so signing must happen inside a client that owns
 * serialisation. It therefore extends {@link ModelProvider} directly rather than
 * {@code HttpModelProvider}, and does its own error translation — the one place
 * where the shared translator does not apply, because there are no HTTP status
 * codes to translate.
 *
 * <p>Deployments are configured with an {@code aws-iam} credential and a region
 * property. There is no base URL: the SDK derives the endpoint from the region.
 */
public class BedrockProvider implements ModelProvider {

    /** Provider id, matching {@code providerId} on a deployment. */
    public static final String PROVIDER_ID = "bedrock";

    private final BedrockClients clients;
    private final BedrockRequestMapper requestMapper;
    private final BedrockResponseMapper responseMapper;

    public BedrockProvider(BedrockClients clients, ObjectMapper objectMapper) {
        this.clients = clients;
        this.requestMapper = new BedrockRequestMapper(PROVIDER_ID, objectMapper);
        this.responseMapper = new BedrockResponseMapper(PROVIDER_ID);
    }

    @Override
    public String providerId() {
        return PROVIDER_ID;
    }

    /**
     * What Converse supports uniformly across model families.
     *
     * <p>Deliberately conservative. Converse is a common denominator over
     * Anthropic, Meta, Mistral and Amazon models, and a capability present on
     * one family is not available on another — JSON schema in particular has no
     * Converse equivalent. The catalog narrows this per model; over-claiming
     * here would produce failures that look like outages.
     */
    @Override
    public ProviderCapabilities capabilities() {
        return new ProviderCapabilities(PROVIDER_ID, EnumSet.of(
                Capability.CHAT,
                Capability.STREAMING,
                Capability.TOOL_CALLING,
                Capability.VISION,
                Capability.PROMPT_CACHING,
                Capability.SYSTEM_PROMPT,
                Capability.STOP_SEQUENCES),
                "bedrock-converse");
    }

    @Override
    public Mono<ChatResponse> chat(ProviderCall call) {
        long startedAt = System.nanoTime();
        return Mono.fromCallable(() -> requestMapper.toConverseRequest(call))
                .flatMap(request -> Mono.fromFuture(
                        () -> clients.forDeployment(call.deployment(), call.credential()).converse(request)))
                .map(response -> responseMapper.toChatResponse(response, call.model(), elapsed(startedAt)))
                .onErrorMap(this::translate);
    }

    /**
     * Streams a completion, bridging the SDK's push-based handler onto a Flux.
     *
     * <p>The SDK delivers events by invoking a visitor on its own event-loop
     * thread rather than by returning a publisher this code can subscribe to, so
     * a sink is the join between the two models. It is
     * {@code unicast().onBackpressureBuffer()} because there is exactly one
     * subscriber — the HTTP response — and because the AWS event stream cannot
     * be back-pressured: dropping events would silently truncate a generation,
     * so buffering is the only honest option.
     */
    @Override
    public Flux<StreamChunk> stream(ProviderCall call) {
        AtomicReference<TokenUsage> usage = new AtomicReference<>(TokenUsage.ZERO);
        AtomicReference<FinishReason> finishReason = new AtomicReference<>(FinishReason.UNKNOWN);

        return Flux.defer(() -> {
            Sinks.Many<StreamChunk> sink = Sinks.many().unicast().onBackpressureBuffer();

            ConverseStreamResponseHandler.Visitor visitor = ConverseStreamResponseHandler.Visitor.builder()
                    .onContentBlockStart(event -> {
                        if (event.start() != null && event.start().toolUse() != null) {
                            sink.tryEmitNext(StreamChunk.toolCall(new StreamChunk.ToolCallDelta(
                                    event.contentBlockIndex() == null ? 0 : event.contentBlockIndex(),
                                    event.start().toolUse().toolUseId(),
                                    event.start().toolUse().name(),
                                    null)));
                        }
                    })
                    .onContentBlockDelta(event -> {
                        if (event.delta() == null) {
                            return;
                        }
                        if (event.delta().text() != null && !event.delta().text().isEmpty()) {
                            sink.tryEmitNext(StreamChunk.text(event.delta().text()));
                        } else if (event.delta().toolUse() != null) {
                            sink.tryEmitNext(StreamChunk.toolCall(new StreamChunk.ToolCallDelta(
                                    event.contentBlockIndex() == null ? 0 : event.contentBlockIndex(),
                                    null, null, event.delta().toolUse().input())));
                        }
                    })
                    .onMessageStop(event -> finishReason.set(responseMapper.toFinishReason(event.stopReason())))
                    .onMetadata(event -> {
                        if (event.usage() != null) {
                            usage.set(responseMapper.toUsage(event.usage()));
                        }
                    })
                    .build();

            ConverseStreamResponseHandler handler = ConverseStreamResponseHandler.builder()
                    .subscriber(visitor)
                    .onError(error -> sink.tryEmitError(translate(error)))
                    .onComplete(() -> {
                        sink.tryEmitNext(StreamChunk.complete(usage.get(), null, finishReason.get()));
                        sink.tryEmitComplete();
                    })
                    .build();

            try {
                clients.forDeployment(call.deployment(), call.credential())
                        .converseStream(requestMapper.toConverseStreamRequest(call), handler);
            } catch (RuntimeException e) {
                return Flux.error(translate(e));
            }

            return Flux.concat(
                    Flux.just(StreamChunk.start(PROVIDER_ID, call.model())),
                    sink.asFlux());
        });
    }

    /**
     * Maps AWS exceptions onto the gateway taxonomy.
     *
     * <p>Bedrock reports conditions through typed exceptions rather than status
     * codes, so this is the Bedrock equivalent of
     * {@code ProviderErrorTranslator}. The retry verdicts are what matter:
     * {@link ThrottlingException} and {@link ModelNotReadyException} are both
     * transient and worth failing over on, while {@link ValidationException} is
     * the caller's request being wrong and will fail identically everywhere.
     */
    private Throwable translate(Throwable error) {
        Throwable cause = unwrap(error);

        if (cause instanceof GatewayException gatewayException) {
            return gatewayException;
        }
        if (cause instanceof ThrottlingException throttling) {
            return new ProviderRateLimitedException("provider",
                    "Bedrock throttled the request: " + throttling.getMessage(), Duration.ofSeconds(1));
        }
        if (cause instanceof ModelTimeoutException timeout) {
            return new ProviderTimeoutException(PROVIDER_ID, Duration.ZERO, timeout);
        }
        if (cause instanceof ModelNotReadyException notReady) {
            // A provisioned-throughput model still warming up. Transient by definition.
            return new ProviderErrorException(PROVIDER_ID, 503, null,
                    "model is not ready: " + notReady.getMessage(), true, notReady);
        }
        if (cause instanceof ValidationException validation) {
            return new ProviderErrorException(PROVIDER_ID, 400, null,
                    validation.getMessage(), false, validation);
        }
        if (cause instanceof software.amazon.awssdk.services.bedrockruntime.model.AccessDeniedException denied) {
            return new AuthenticationException(PROVIDER_ID, denied.getMessage(), denied);
        }
        if (cause instanceof BedrockRuntimeException bedrock) {
            int status = bedrock.statusCode();
            return new ProviderErrorException(PROVIDER_ID, status, bedrock.requestId(),
                    bedrock.getMessage(), status >= 500, bedrock);
        }
        if (cause instanceof java.util.concurrent.TimeoutException) {
            return new ProviderTimeoutException(PROVIDER_ID, Duration.ZERO, cause);
        }
        return new ProviderErrorException(PROVIDER_ID, null, null,
                cause.getMessage() == null ? cause.getClass().getSimpleName() : cause.getMessage(),
                true, cause);
    }

    /** {@code Mono.fromFuture} wraps failures in a CompletionException; the real cause is underneath. */
    private Throwable unwrap(Throwable error) {
        if (error instanceof java.util.concurrent.CompletionException && error.getCause() != null) {
            return error.getCause();
        }
        return error;
    }

    private static Duration elapsed(long startedAtNanos) {
        return Duration.ofNanos(System.nanoTime() - startedAtNanos);
    }
}
