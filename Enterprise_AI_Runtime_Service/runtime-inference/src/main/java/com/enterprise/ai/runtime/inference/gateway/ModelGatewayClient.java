package com.enterprise.ai.runtime.inference.gateway;

import com.enterprise.ai.runtime.common.exception.InferenceException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.reactive.function.client.WebClientResponseException;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The runtime's only outbound path to a model.
 *
 * <p>The {@code Client} suffix is retained here deliberately, and it is the one
 * place in this codebase where it carries information: the Model Gateway is
 * genuinely a separate deployable on the other side of a network boundary, with
 * the latency, timeouts and failure modes that implies. The prompt and policy
 * resolvers read an in-process cache and are named for what they do, precisely
 * so that this class reads differently.
 *
 * <p>This class speaks one protocol to one internal service. It does not know
 * that OpenAI or Anthropic exist, and if it ever needs to, the boundary has
 * failed. Retry, circuit breaking and fallback are applied a layer up in
 * {@link com.enterprise.ai.runtime.inference.DefaultInferenceExecutor}, so this
 * stays a straight-line translation that is easy to test against a mock server.
 */
public class ModelGatewayClient {

    private static final Logger log = LoggerFactory.getLogger(ModelGatewayClient.class);

    private static final String SSE_DONE = "[DONE]";

    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    public ModelGatewayClient(WebClient webClient, ObjectMapper objectMapper) {
        this.webClient = webClient;
        this.objectMapper = objectMapper;
    }

    /**
     * Executes a blocking completion.
     *
     * @param request the inference request
     * @param timeout ceiling for this attempt, from the routing policy
     */
    public Mono<GatewayProtocol.InferenceResponse> chat(GatewayProtocol.InferenceRequest request,
                                                        Duration timeout) {
        return webClient.post()
                .uri(GatewayProtocol.CHAT_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(GatewayProtocol.InferenceResponse.class)
                .timeout(timeout)
                .onErrorMap(this::translate);
    }

    /**
     * Executes a streamed completion.
     *
     * <p><strong>No read timeout.</strong> A stream may legitimately pause for
     * seconds between tokens while a model reasons, and a read timeout severs
     * healthy streams mid-answer — producing a truncated response that looks like
     * a model failure and is nearly impossible to diagnose from a log. The stream
     * ends when the gateway ends it or when the subscriber cancels.
     *
     * <p>Cancellation propagates: dropping the subscription closes the connection,
     * which tells the gateway to stop generating. Without that, a caller who
     * navigates away leaves tokens being generated and billed with nobody
     * waiting for them.
     */
    public Flux<GatewayProtocol.StreamEvent> stream(GatewayProtocol.InferenceRequest request) {
        return webClient.post()
                .uri(GatewayProtocol.STREAM_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .bodyValue(request)
                .retrieve()
                .bodyToFlux(String.class)
                .filter(data -> !data.isBlank() && !SSE_DONE.equals(data.trim()))
                .map(this::parseEvent)
                .onErrorMap(this::translate);
    }

    /**
     * Requests embeddings.
     *
     * <p>Present because retrieval implementations need vectors, and they must
     * obtain them through the same governed path as everything else. A retriever
     * that calls an embedding provider directly reintroduces exactly the
     * credential sprawl the gateway exists to remove.
     */
    public Mono<GatewayProtocol.EmbeddingResponse> embeddings(GatewayProtocol.EmbeddingRequest request,
                                                              Duration timeout) {
        return webClient.post()
                .uri(GatewayProtocol.EMBEDDINGS_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(GatewayProtocol.EmbeddingResponse.class)
                .timeout(timeout)
                .onErrorMap(this::translate);
    }

    /** Invokes a registered tool through the gateway. */
    public Mono<GatewayProtocol.ToolResponse> invokeTool(GatewayProtocol.ToolRequest request,
                                                         Duration timeout) {
        return webClient.post()
                .uri(GatewayProtocol.TOOLS_PATH)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(request)
                .retrieve()
                .bodyToMono(GatewayProtocol.ToolResponse.class)
                .timeout(timeout)
                .onErrorMap(this::translate);
    }

    /**
     * Reads the gateway's health.
     *
     * <p>Consumed by this service's <em>readiness</em> probe, never its liveness
     * probe. A runtime instance whose gateway is down is still a healthy process
     * that should not be restarted; restarting it would only add a cold start to
     * an outage it cannot fix.
     */
    public Mono<GatewayProtocol.HealthResponse> health(Duration timeout) {
        return webClient.get()
                .uri(GatewayProtocol.HEALTH_PATH)
                .retrieve()
                .bodyToMono(GatewayProtocol.HealthResponse.class)
                .timeout(timeout)
                .onErrorResume(failure -> {
                    log.debug("model gateway health check failed: {}", failure.toString());
                    return Mono.just(new GatewayProtocol.HealthResponse("DOWN", Map.of()));
                });
    }

    private GatewayProtocol.StreamEvent parseEvent(String data) {
        try {
            return objectMapper.readValue(data, GatewayProtocol.StreamEvent.class);
        } catch (Exception e) {
            throw InferenceException.malformedResponse("stream event: " + e.getMessage());
        }
    }

    /**
     * Turns a transport or HTTP failure into the runtime's typed exception,
     * preserving the gateway's own retryable verdict where it supplied one.
     */
    private Throwable translate(Throwable failure) {
        if (failure instanceof InferenceException already) {
            return already;
        }
        if (failure instanceof WebClientResponseException http) {
            GatewayProtocol.GatewayError error = readError(http);
            if (error != null) {
                return new InferenceException(
                        error.provider(),
                        error.providerStatus(),
                        // Fall back to status-based classification only when the
                        // gateway expressed no opinion.
                        error.retryable() != null ? error.retryable() : isRetryableStatus(http.getStatusCode().value()),
                        error.message() == null ? http.getMessage() : error.message(),
                        http);
            }
            return new InferenceException("model-gateway", http.getStatusCode().value(),
                    isRetryableStatus(http.getStatusCode().value()),
                    "the model gateway returned " + http.getStatusCode().value(), http);
        }
        // Connect failures, DNS failures, timeouts and cancelled connections.
        return InferenceException.gatewayUnreachable(failure.toString(), failure);
    }

    private GatewayProtocol.GatewayError readError(WebClientResponseException http) {
        try {
            var root = objectMapper.readTree(http.getResponseBodyAsString());
            var error = root.path("error");
            return error.isObject()
                    ? objectMapper.treeToValue(error, GatewayProtocol.GatewayError.class)
                    : null;
        } catch (Exception e) {
            // A non-JSON body — a proxy's HTML error page, a truncated response —
            // is not itself worth reporting. The status still says what to do.
            return null;
        }
    }

    private static boolean isRetryableStatus(int status) {
        return status == 408 || status == 429 || status >= 500;
    }

    /** Type token retained for callers that read raw embedding payloads. */
    static final ParameterizedTypeReference<List<List<Double>>> EMBEDDING_TYPE =
            new ParameterizedTypeReference<>() {
            };
}
