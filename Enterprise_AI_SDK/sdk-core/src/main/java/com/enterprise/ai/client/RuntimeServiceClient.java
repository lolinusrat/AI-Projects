package com.enterprise.ai.client;

import com.enterprise.ai.api.ChatRequest;
import com.enterprise.ai.api.ChatResponse;
import com.enterprise.ai.api.CostEstimate;
import com.enterprise.ai.api.FinishReason;
import com.enterprise.ai.api.TokenUsage;
import com.enterprise.ai.config.SDKConfiguration;
import com.enterprise.ai.context.RequestContext;
import com.enterprise.ai.error.ErrorMapper;
import com.enterprise.ai.structured.StructuredOutputBinder;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Transport for blocking calls to the Enterprise AI Runtime Service.
 *
 * <p>This class is the SDK's only outbound dependency. It speaks one protocol to
 * one internal service; it does not know that OpenAI or Anthropic exist. That is
 * the whole point of the split — vendor churn, key rotation and model migration
 * happen behind the gateway, and no application redeploys because a provider
 * changed its wire format.
 *
 * <p>Retry and circuit breaking are applied a layer up, in
 * {@link com.enterprise.ai.resilience.RetryPolicy}, so this class stays a
 * straight-line request/response translation and remains easy to test against a
 * mock server.
 */
public class RuntimeServiceClient {

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final ErrorMapper errorMapper;
    private final StructuredOutputBinder binder;
    private final PayloadFactory payloadFactory;

    public RuntimeServiceClient(RestClient restClient, ObjectMapper objectMapper, ErrorMapper errorMapper,
                                StructuredOutputBinder binder, SDKConfiguration configuration) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.errorMapper = errorMapper;
        this.binder = binder;
        this.payloadFactory = new PayloadFactory(configuration, binder);
    }

    /**
     * Submits a request and returns the completed response.
     *
     * @param request the caller's intent
     * @param context identity for this invocation
     * @return the mapped response
     * @throws com.enterprise.ai.api.exception.EnterpriseAIException on any failure
     */
    public ChatResponse chat(ChatRequest request, RequestContext context) {
        RuntimeProtocol.ChatPayload payload = payloadFactory.create(request, context);
        long startedAt = System.nanoTime();

        String body;
        try {
            body = restClient.post()
                    .uri(RuntimeProtocol.CHAT_PATH)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(String.class);
        } catch (RestClientResponseException e) {
            throw errorMapper.map(e.getStatusCode().value(), e.getResponseBodyAsString());
        } catch (ResourceAccessException e) {
            // Connect and read timeouts land here; the retry policy treats them as retryable.
            throw new ErrorMapper.RuntimeServiceException(503, true,
                    "could not reach the runtime service: " + e.getMessage());
        }

        Duration latency = Duration.ofNanos(System.nanoTime() - startedAt);
        return toChatResponse(readResult(body), request, context, latency);
    }

    private RuntimeProtocol.ChatResult readResult(String body) {
        if (body == null || body.isBlank()) {
            throw new ErrorMapper.RuntimeServiceException(502, true,
                    "the runtime service returned an empty body");
        }
        try {
            return objectMapper.readValue(body, RuntimeProtocol.ChatResult.class);
        } catch (Exception e) {
            // Malformed JSON from our own platform is a deploy-skew bug, not a
            // transient one — retrying it would just repeat the same parse failure.
            throw new ErrorMapper.RuntimeServiceException(502, false,
                    "could not parse the runtime service response: " + e.getMessage());
        }
    }

    private ChatResponse toChatResponse(RuntimeProtocol.ChatResult result, ChatRequest request,
                                        RequestContext context, Duration latency) {
        ChatResponse.Builder response = ChatResponse.builder()
                .content(result.content())
                .provider(result.provider())
                .model(result.model())
                .modelProfile(result.modelProfile())
                .promptVersion(result.promptVersion())
                .usage(toUsage(result.usage()))
                .cost(toCost(result.cost()))
                .finishReason(toFinishReason(result.finishReason(), result.cached()))
                .context(context)
                .latency(latency)
                .fromCache(result.cached())
                .evaluationScore(result.evaluationScore())
                .metadata(result.metadata() == null ? Map.of() : result.metadata());

        if (request.responseType() != null) {
            response.structured(binder.bind(result.structured(), result.content(), request.responseType()));
        }
        return response.build();
    }

    static TokenUsage toUsage(RuntimeProtocol.WireUsage usage) {
        if (usage == null) {
            return TokenUsage.ZERO;
        }
        // Clamp rather than trust: a gateway bug reporting more cached tokens than
        // input tokens should not blow up every caller's request.
        long cached = Math.min(usage.cachedInputTokens(), usage.inputTokens());
        return new TokenUsage(usage.inputTokens(), usage.outputTokens(), cached);
    }

    static CostEstimate toCost(RuntimeProtocol.WireCost cost) {
        if (cost == null) {
            return CostEstimate.ZERO_USD;
        }
        return new CostEstimate(
                new BigDecimal(cost.inputCost()),
                new BigDecimal(cost.outputCost()),
                cost.currency());
    }

    static FinishReason toFinishReason(String reason, boolean cached) {
        if (cached) {
            return FinishReason.CACHED;
        }
        if (reason == null) {
            return FinishReason.UNKNOWN;
        }
        try {
            return FinishReason.valueOf(reason.toUpperCase());
        } catch (IllegalArgumentException e) {
            // A finish reason the SDK does not know about is not worth failing over.
            return FinishReason.UNKNOWN;
        }
    }
}
