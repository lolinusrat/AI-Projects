package com.enterprise.gateway.api.web;

import com.enterprise.gateway.common.model.ContentPart;
import com.enterprise.gateway.common.model.CostEstimate;
import com.enterprise.gateway.common.model.EmbeddingRequest;
import com.enterprise.gateway.common.model.FinishReason;
import com.enterprise.gateway.common.model.InferenceParameters;
import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.common.model.InferenceResponse;
import com.enterprise.gateway.common.model.Message;
import com.enterprise.gateway.common.model.RequestAttribution;
import com.enterprise.gateway.common.model.ResponseFormat;
import com.enterprise.gateway.common.model.Role;
import com.enterprise.gateway.common.model.RoutingAttempt;
import com.enterprise.gateway.common.model.ToolChoice;
import com.enterprise.gateway.common.model.ToolDefinition;
import com.enterprise.gateway.common.model.ToolRequest;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.lang.Nullable;

/**
 * The wire contract between the Runtime Service and the Model Gateway.
 *
 * <p>Kept in one file on purpose: this is an interface between two
 * independently deployed components, and a reviewer should be able to read the
 * whole of it at once rather than reconstructing it from a dozen DTO classes.
 *
 * <p>These types exist separately from the domain model rather than the domain
 * records being serialised directly. The two look similar today and that is
 * fine — the point is that they are allowed to diverge. A field can be added to
 * {@code InferenceRequest} for internal use without appearing on a published
 * API, and a wire field can be kept after the domain stops using it so that a
 * Runtime Service one version behind still deserialises.
 *
 * <p>Request types tolerate unknown fields so that a newer Runtime Service can
 * send a field this gateway has not learned yet without failing outright.
 */
public final class GatewayProtocol {

    /** Base path for every endpoint. Internal, and never routed from outside the mesh. */
    public static final String BASE_PATH = "/internal";

    private GatewayProtocol() {
    }

    // --------------------------------------------------------------- requests

    /**
     * A chat or streaming completion request.
     *
     * <p>{@code modelProfile} is a logical name. There is deliberately no field
     * in which a caller could name a provider or a vendor model: if one existed,
     * some application would eventually use it, and the indirection that makes a
     * vendor migration a catalog edit would be gone.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChatPayload(
            @Nullable String requestId,
            @NotNull String modelProfile,
            @NotEmpty List<WireMessage> messages,
            @Nullable WireParameters parameters,
            @Nullable List<WireTool> tools,
            @Nullable WireToolChoice toolChoice,
            @Nullable WireResponseFormat responseFormat,
            @NotNull WireAttribution attribution,
            @Nullable Map<String, String> metadata) {

        /** Converts to the domain request the gateway executes. */
        public InferenceRequest toDomain(boolean stream) {
            return InferenceRequest.builder()
                    .requestId(requestId)
                    .modelProfile(modelProfile)
                    .messages(messages.stream().map(WireMessage::toDomain).toList())
                    .parameters(parameters == null ? InferenceParameters.DEFAULTS : parameters.toDomain())
                    .tools(tools == null ? List.of() : tools.stream().map(WireTool::toDomain).toList())
                    .toolChoice(toolChoice == null ? ToolChoice.AUTO : toolChoice.toDomain())
                    .responseFormat(responseFormat == null ? ResponseFormat.TEXT : responseFormat.toDomain())
                    .attribution(attribution.toDomain())
                    .stream(stream)
                    .metadata(metadata)
                    .build();
        }
    }

    /** A tool-selection request. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ToolPayload(
            @Nullable String requestId,
            @NotNull String modelProfile,
            @NotEmpty List<WireMessage> messages,
            @NotEmpty List<WireTool> tools,
            @Nullable WireToolChoice toolChoice,
            @Nullable WireParameters parameters,
            @NotNull WireAttribution attribution) {

        public ToolRequest toDomain() {
            return new ToolRequest(
                    requestId,
                    modelProfile,
                    messages.stream().map(WireMessage::toDomain).toList(),
                    tools.stream().map(WireTool::toDomain).toList(),
                    toolChoice == null ? ToolChoice.REQUIRED : toolChoice.toDomain(),
                    parameters == null ? InferenceParameters.DEFAULTS : parameters.toDomain(),
                    attribution.toDomain());
        }
    }

    /** An embedding request. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EmbeddingPayload(
            @Nullable String requestId,
            @NotNull String modelProfile,
            @NotEmpty List<String> inputs,
            @Nullable Integer dimensions,
            @NotNull WireAttribution attribution) {

        public EmbeddingRequest toDomain() {
            return new EmbeddingRequest(requestId, modelProfile, inputs, dimensions, attribution.toDomain());
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WireMessage(@NotNull String role, @NotNull List<WirePart> content) {

        public Message toDomain() {
            return new Message(
                    Role.valueOf(role.toUpperCase(java.util.Locale.ROOT)),
                    content.stream().map(WirePart::toDomain).toList());
        }

        public static WireMessage fromDomain(Message message) {
            return new WireMessage(message.role().name().toLowerCase(java.util.Locale.ROOT),
                    message.content().stream().map(WirePart::fromDomain).toList());
        }
    }

    /**
     * One content part.
     *
     * <p>Flat with a {@code type} discriminator rather than a polymorphic
     * hierarchy: it keeps the JSON obvious to anyone reading a captured request,
     * and it keeps an unrecognised type a validation failure with a clear
     * message rather than a Jackson subtype-resolution error.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WirePart(
            @NotNull String type,
            @Nullable String text,
            @Nullable String mediaType,
            @Nullable String data,
            @Nullable String uri,
            @Nullable String id,
            @Nullable String name,
            @Nullable String arguments,
            @Nullable String toolCallId,
            @Nullable Boolean error) {

        public ContentPart toDomain() {
            return switch (type) {
                case "text" -> new ContentPart.Text(text == null ? "" : text);
                case "image" -> new ContentPart.Image(mediaType, data, uri);
                case "audio" -> new ContentPart.Audio(mediaType, data);
                case "tool_call" -> new ContentPart.ToolCall(id, name, arguments);
                case "tool_result" -> new ContentPart.ToolResult(
                        toolCallId, text == null ? "" : text, Boolean.TRUE.equals(error));
                default -> throw new com.enterprise.gateway.common.error.InvalidRequestException(
                        "content.type", "unknown content part type '" + type + "'");
            };
        }

        public static WirePart fromDomain(ContentPart part) {
            return switch (part) {
                case ContentPart.Text value ->
                        new WirePart("text", value.text(), null, null, null, null, null, null, null, null);
                case ContentPart.Image value ->
                        new WirePart("image", null, value.mediaType(), value.data(), value.uri(),
                                null, null, null, null, null);
                case ContentPart.Audio value ->
                        new WirePart("audio", null, value.mediaType(), value.data(), null,
                                null, null, null, null, null);
                case ContentPart.ToolCall value ->
                        new WirePart("tool_call", null, null, null, null,
                                value.id(), value.name(), value.argumentsJson(), null, null);
                case ContentPart.ToolResult value ->
                        new WirePart("tool_result", value.content(), null, null, null,
                                null, null, null, value.toolCallId(), value.error());
            };
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WireParameters(
            @Nullable Double temperature,
            @Nullable Double topP,
            @Nullable Integer topK,
            @Nullable Integer maxOutputTokens,
            @Nullable List<String> stopSequences,
            @Nullable Long seed,
            @Nullable Double presencePenalty,
            @Nullable Double frequencyPenalty,
            @Nullable String reasoningEffort) {

        public InferenceParameters toDomain() {
            return new InferenceParameters(temperature, topP, topK, maxOutputTokens,
                    stopSequences == null ? List.of() : stopSequences,
                    seed, presencePenalty, frequencyPenalty, reasoningEffort);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WireTool(@NotNull String name, @Nullable String description, @NotNull JsonNode parameters) {

        public ToolDefinition toDomain() {
            return new ToolDefinition(name, description, parameters);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WireToolChoice(@NotNull String mode, @Nullable String name) {

        public ToolChoice toDomain() {
            ToolChoice.Mode parsed = ToolChoice.Mode.valueOf(mode.toUpperCase(java.util.Locale.ROOT));
            return new ToolChoice(parsed, name);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WireResponseFormat(
            @NotNull String kind,
            @Nullable JsonNode schema,
            @Nullable String name,
            @Nullable Boolean strict) {

        public ResponseFormat toDomain() {
            ResponseFormat.Kind parsed = ResponseFormat.Kind.valueOf(kind.toUpperCase(java.util.Locale.ROOT));
            return new ResponseFormat(parsed, schema, name, Boolean.TRUE.equals(strict));
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WireAttribution(
            @Nullable String tenantId,
            @NotNull String applicationId,
            @Nullable String useCase,
            @Nullable String environment,
            @Nullable String region,
            @Nullable String principalId) {

        public RequestAttribution toDomain() {
            return new RequestAttribution(tenantId, applicationId, useCase, environment, region, principalId);
        }
    }

    // -------------------------------------------------------------- responses

    /** A completed chat response. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ChatResult(
            String requestId,
            List<WirePart> content,
            String text,
            String modelProfile,
            String provider,
            String deployment,
            String model,
            String finishReason,
            WireUsage usage,
            WireCost cost,
            long latencyMillis,
            int attempts,
            List<WireAttempt> routingTrail,
            Map<String, String> metadata) {

        public static ChatResult fromDomain(InferenceResponse response) {
            return new ChatResult(
                    response.requestId(),
                    response.content().stream().map(WirePart::fromDomain).toList(),
                    response.text(),
                    response.modelProfile(),
                    response.providerId(),
                    response.deploymentId(),
                    response.model(),
                    response.finishReason().name(),
                    WireUsage.fromDomain(response.usage()),
                    WireCost.fromDomain(response.cost()),
                    response.latency().toMillis(),
                    response.attempts(),
                    response.routingTrail().stream().map(WireAttempt::fromDomain).toList(),
                    response.metadata());
        }
    }

    /** One streamed event. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record StreamEvent(
            String type,
            @Nullable String text,
            @Nullable WireToolCallDelta toolCall,
            @Nullable WireUsage usage,
            @Nullable WireCost cost,
            @Nullable String finishReason,
            @Nullable String provider,
            @Nullable String model,
            @Nullable String errorCode,
            @Nullable String errorMessage) {

        public static StreamEvent fromDomain(com.enterprise.gateway.common.model.StreamChunk chunk) {
            return new StreamEvent(
                    chunk.type().name(),
                    chunk.textDelta(),
                    chunk.toolCallDelta() == null ? null : new WireToolCallDelta(
                            chunk.toolCallDelta().index(),
                            chunk.toolCallDelta().id(),
                            chunk.toolCallDelta().name(),
                            chunk.toolCallDelta().argumentsDelta()),
                    chunk.usage() == null ? null : WireUsage.fromDomain(chunk.usage()),
                    chunk.cost() == null ? null : WireCost.fromDomain(chunk.cost()),
                    chunk.finishReason() == null ? null : chunk.finishReason().name(),
                    chunk.providerId(),
                    chunk.model(),
                    chunk.errorCode(),
                    chunk.errorMessage());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record WireToolCallDelta(int index, @Nullable String id,
                                    @Nullable String name, @Nullable String argumentsDelta) {
    }

    /** The tools a model chose. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ToolResult(
            String requestId,
            List<WireToolCall> toolCalls,
            String text,
            String finishReason,
            String provider,
            String model,
            WireUsage usage,
            @Nullable WireCost cost,
            long latencyMillis) {

        public static ToolResult fromDomain(com.enterprise.gateway.common.model.ToolResponse response) {
            return new ToolResult(
                    response.requestId(),
                    response.toolCalls().stream()
                            .map(call -> new WireToolCall(call.id(), call.name(), call.argumentsJson()))
                            .toList(),
                    response.text(),
                    response.finishReason().name(),
                    response.providerId(),
                    response.model(),
                    WireUsage.fromDomain(response.usage()),
                    response.cost() == null ? null : WireCost.fromDomain(response.cost()),
                    response.latency().toMillis());
        }
    }

    public record WireToolCall(String id, String name, String arguments) {
    }

    /** Embedding vectors. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record EmbeddingResult(
            String requestId,
            List<float[]> vectors,
            int dimensions,
            String modelProfile,
            String provider,
            String model,
            WireUsage usage,
            @Nullable WireCost cost,
            long latencyMillis) {

        public static EmbeddingResult fromDomain(com.enterprise.gateway.common.model.EmbeddingResponse response) {
            return new EmbeddingResult(
                    response.requestId(),
                    response.vectors(),
                    response.dimensions(),
                    response.modelProfile(),
                    response.providerId(),
                    response.model(),
                    WireUsage.fromDomain(response.usage()),
                    response.cost() == null ? null : WireCost.fromDomain(response.cost()),
                    response.latency().toMillis());
        }
    }

    public record WireUsage(
            long inputTokens,
            long outputTokens,
            long cachedInputTokens,
            long cacheWriteTokens,
            long reasoningTokens,
            long totalTokens) {

        public static WireUsage fromDomain(com.enterprise.gateway.common.model.TokenUsage usage) {
            return new WireUsage(usage.inputTokens(), usage.outputTokens(), usage.cachedInputTokens(),
                    usage.cacheWriteTokens(), usage.reasoningTokens(), usage.totalTokens());
        }
    }

    public record WireCost(String provider, String model, BigDecimal inputCost, BigDecimal outputCost,
                           BigDecimal cacheCost, BigDecimal totalCost, String currency) {

        public static WireCost fromDomain(CostEstimate cost) {
            return new WireCost(cost.provider(), cost.model(), cost.inputCost(), cost.outputCost(),
                    cost.cacheCost(), cost.totalCost(), cost.currency());
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record WireAttempt(String provider, String deployment, String model, String outcome,
                              long latencyMillis, @Nullable String errorCode, @Nullable String detail) {

        public static WireAttempt fromDomain(RoutingAttempt attempt) {
            return new WireAttempt(attempt.providerId(), attempt.deploymentId(), attempt.model(),
                    attempt.outcome().name(), attempt.latency().toMillis(),
                    attempt.errorCode(), attempt.detail());
        }
    }

    // --------------------------------------------------------- discovery

    /** One model profile on {@code GET /internal/models}. */
    public record ModelDescriptor(String modelProfile, String description, List<String> capabilities,
                                  int contextWindow, int maxOutputTokens, int routeCount, boolean available) {
    }

    /** One provider on {@code GET /internal/providers}. */
    public record ProviderDescriptor(String provider, String wireProtocol, List<String> capabilities,
                                     List<DeploymentDescriptor> deployments) {
    }

    /** One deployment of a provider. */
    public record DeploymentDescriptor(String deployment, String region, boolean enabled, String health,
                                       String circuitState, double successRate, long averageLatencyMillis) {
    }

    // ------------------------------------------------------------------ error

    /**
     * The error envelope.
     *
     * <p>Shaped to match what the Enterprise AI SDK's error mapper already parses,
     * so a gateway failure can be passed through by the Runtime Service and still
     * arrive at an application as a typed exception. Reshaping it here would
     * force a translation layer in the Runtime Service that adds nothing.
     */
    public record ErrorEnvelope(ErrorBody error) {

        public static ErrorEnvelope of(String type, String message, Map<String, Object> details) {
            return new ErrorEnvelope(new ErrorBody(type, message, details));
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ErrorBody(String type, String message, Map<String, Object> details) {
    }

    /** {@code GET /internal/health}. */
    public record HealthResult(String status, int providers, int deployments, int profiles,
                               List<DeploymentDescriptor> unhealthy) {
    }
}
