package com.enterprise.ai.client;

import com.enterprise.ai.api.ChatRequest;
import com.enterprise.ai.api.ChatResponse;
import com.enterprise.ai.api.EnterpriseAIClient;
import com.enterprise.ai.api.StreamChunk;
import com.enterprise.ai.config.SDKConfiguration;
import com.enterprise.ai.context.RequestContext;
import com.enterprise.ai.context.RequestContextHolder;
import com.enterprise.ai.observability.AIMetrics;
import com.enterprise.ai.resilience.RetryPolicy;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.Nullable;
import reactor.core.publisher.Flux;

/**
 * Default {@link EnterpriseAIClient}: assembles request identity, applies
 * resilience, delegates transport, and records telemetry.
 *
 * <p>The ordering here is deliberate. Context is established <em>first</em>, so a
 * failure that never reaches the runtime service is still attributable to an
 * application and use case. Metrics are recorded in a {@code finally}-shaped
 * path, so failures are counted rather than silently missing — the usual reason
 * a dashboard shows a suspiciously perfect success rate.
 */
public class DefaultEnterpriseAIClient implements EnterpriseAIClient {

    private static final Logger log = LoggerFactory.getLogger(DefaultEnterpriseAIClient.class);

    private static final String OPERATION_CHAT = "enterprise-ai.chat";
    private static final String OPERATION_STREAM = "enterprise-ai.stream";

    private final RuntimeServiceClient runtimeServiceClient;
    private final StreamingClient streamingClient;
    private final RetryPolicy retryPolicy;
    private final SDKConfiguration configuration;
    private final AIMetrics metrics;

    /**
     * @param runtimeServiceClient transport for blocking calls
     * @param streamingClient      transport for streamed calls
     * @param retryPolicy          retry and circuit breaking
     * @param configuration        resolved SDK configuration
     * @param metrics              instrumentation, or {@code null} to disable it
     */
    public DefaultEnterpriseAIClient(RuntimeServiceClient runtimeServiceClient,
                                     StreamingClient streamingClient,
                                     RetryPolicy retryPolicy,
                                     SDKConfiguration configuration,
                                     @Nullable AIMetrics metrics) {
        this.runtimeServiceClient = runtimeServiceClient;
        this.streamingClient = streamingClient;
        this.retryPolicy = retryPolicy;
        this.configuration = configuration;
        this.metrics = metrics;
    }

    @Override
    public ChatResponse chat(ChatRequest request) {
        RequestContext context = newContext(request);
        long startedAt = System.nanoTime();

        try (RequestContextHolder.Scope ignored = RequestContextHolder.open(context)) {
            ChatResponse response = retryPolicy.execute(OPERATION_CHAT,
                    () -> runtimeServiceClient.chat(request, context));

            if (metrics != null) {
                metrics.recordSuccess(context, response);
            }
            log.debug("chat completed: profile={} model={} tokens={} cost={}",
                    response.modelProfile(), response.model(),
                    response.usage().totalTokens(), response.cost().totalCost());
            return response;

        } catch (RuntimeException e) {
            recordFailure(context, startedAt, e);
            throw e;
        }
    }

    @Override
    public Flux<StreamChunk> stream(ChatRequest request) {
        RequestContext context = newContext(request);

        // Defer everything: the flux is cold, so no work — and no context binding —
        // happens until a subscriber actually arrives.
        return Flux.defer(() -> {
            long startedAt = System.nanoTime();
            RequestContextHolder.Scope scope = RequestContextHolder.open(context);

            return streamingClient
                    .stream(request, context, terminal -> recordStreamSuccess(context, startedAt, terminal))
                    .doOnError(error -> recordFailure(context, startedAt, error))
                    .doFinally(signal -> scope.close());
        });
    }

    /**
     * Builds the identity for one invocation, layering per-request overrides over
     * application-wide configuration.
     */
    private RequestContext newContext(ChatRequest request) {
        Map<String, String> tags = new LinkedHashMap<>(configuration.defaultTags());
        tags.putAll(request.tags());

        RequestContext inherited = RequestContextHolder.current();

        return RequestContext.builder()
                // Join an in-flight trace when one exists so AI calls appear in the
                // same waterfall as the rest of the request that triggered them.
                .traceId(inherited != null ? inherited.traceId() : null)
                .requestId(UUID.randomUUID().toString())
                .applicationId(configuration.applicationId())
                .useCase(request.useCase() != null ? request.useCase() : configuration.useCase())
                .environment(configuration.environment())
                .region(configuration.region())
                .userId(request.userId())
                .tenantId(request.tenantId())
                .sessionId(request.sessionId())
                .tags(tags)
                .build();
    }

    /**
     * Reports a completed stream as a synthetic response so streamed and blocking
     * calls land on the same meters rather than in two incomparable places.
     */
    private void recordStreamSuccess(RequestContext context, long startedAt, StreamChunk terminal) {
        if (metrics == null) {
            return;
        }
        ChatResponse.Builder response = ChatResponse.builder()
                .context(context)
                .modelProfile(configuration.modelProfile())
                .latency(Duration.ofNanos(System.nanoTime() - startedAt));
        if (terminal.usage() != null) {
            response.usage(terminal.usage());
        }
        if (terminal.cost() != null) {
            response.cost(terminal.cost());
        }
        if (terminal.finishReason() != null) {
            response.finishReason(terminal.finishReason());
        }
        metrics.recordSuccess(context, response.build());
    }

    private void recordFailure(RequestContext context, long startedAt, Throwable error) {
        if (metrics != null) {
            metrics.recordFailure(context, Duration.ofNanos(System.nanoTime() - startedAt), error);
        }
        log.warn("AI request {} failed: {}", context.requestId(), error.toString());
    }
}
