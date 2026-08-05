package com.enterprise.ai.runtime.inference.gateway;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonRawValue;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;

/**
 * The wire contract between the Runtime Service and the Model Gateway.
 *
 * <p>Kept in one file, like the SDK's protocol, because it is an interface
 * between two independently deployed components.
 *
 * <p>Read the request type for what this boundary is worth: it names a
 * <em>model profile</em>, and there is no field for a provider, a model, an
 * endpoint or a credential. That absence is the whole architecture. A vendor
 * migration, a key rotation or a new provider is a change inside the gateway,
 * and this service does not rebuild.
 *
 * <p>Response types are tolerant readers. The gateway is deployed more often
 * than the runtime — it changes whenever a vendor does — so the runtime must
 * accept fields it has never seen.
 */
public final class GatewayProtocol {

    public static final String CHAT_PATH = "/v1/inference/chat";
    public static final String STREAM_PATH = "/v1/inference/stream";
    public static final String EMBEDDINGS_PATH = "/v1/inference/embeddings";
    public static final String TOOLS_PATH = "/v1/inference/tools";
    public static final String HEALTH_PATH = "/v1/health";

    private GatewayProtocol() {
    }

    // ---------------------------------------------------------------- request

    /**
     * A request to execute a model profile.
     *
     * @param modelProfile    the operator-owned profile to execute
     * @param system          operator-authored framing
     * @param messages        conversation turns, oldest first
     * @param maxOutputTokens ceiling, already clamped to the profile's
     * @param temperature     sampling, already clamped to the profile's
     * @param responseSchema  raw JSON Schema for constrained decoding; null when unstructured
     * @param stream          whether to stream
     * @param attributes      request identity, so the gateway's own accounting can attribute spend
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record InferenceRequest(
            String modelProfile,
            String system,
            List<WireMessage> messages,
            Integer maxOutputTokens,
            Double temperature,
            // Raw, because the runtime treats a caller's schema as opaque: it
            // forwards it without interpreting it, and re-parsing to re-serialise
            // would only create an opportunity to corrupt it.
            @JsonRawValue String responseSchema,
            boolean stream,
            Map<String, String> attributes) {
    }

    /** One conversation turn. */
    public record WireMessage(String role, String content) {
    }

    /**
     * A request for embeddings.
     *
     * @param modelProfile the profile whose embedding model to use
     * @param inputs       texts to embed
     * @param attributes   request identity
     */
    public record EmbeddingRequest(String modelProfile, List<String> inputs,
                                   Map<String, String> attributes) {
    }

    /**
     * A request to invoke a tool through the gateway.
     *
     * @param modelProfile the profile to execute
     * @param toolName     the registered tool
     * @param arguments    raw JSON arguments
     * @param attributes   request identity
     */
    public record ToolRequest(String modelProfile, String toolName,
                              @JsonRawValue String arguments, Map<String, String> attributes) {
    }

    // --------------------------------------------------------------- response

    /**
     * A completed inference.
     *
     * @param content      generated text
     * @param structured   parsed JSON when a schema was enforced
     * @param provider     which provider served it
     * @param model        which model served it
     * @param usage        token accounting as the vendor reported it
     * @param cost         money, priced by the gateway's catalog
     * @param finishReason why generation stopped
     * @param metadata     bounded diagnostic annotations
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record InferenceResponse(
            String content,
            JsonNode structured,
            String provider,
            String model,
            WireUsage usage,
            WireCost cost,
            String finishReason,
            Map<String, String> metadata) {
    }

    /** Token accounting. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WireUsage(long inputTokens, long outputTokens, long cachedInputTokens) {
    }

    /**
     * Cost.
     *
     * <p>Strings on the wire so no precision is lost to JSON's double-based
     * number type before the figure reaches a chargeback ledger.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WireCost(String inputCost, String outputCost, String currency) {
    }

    /**
     * One server-sent event on the streaming endpoint.
     *
     * @param type         {@code delta}, {@code final} or {@code error}
     * @param text         incremental text, on {@code delta}
     * @param usage        token accounting, on {@code final}
     * @param cost         money, on {@code final}
     * @param finishReason why generation stopped, on {@code final}
     * @param error        the failure, on {@code error}
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StreamEvent(
            String type,
            String text,
            WireUsage usage,
            WireCost cost,
            String finishReason,
            String provider,
            String model,
            GatewayError error) {

        public static final String TYPE_DELTA = "delta";
        public static final String TYPE_FINAL = "final";
        public static final String TYPE_ERROR = "error";
    }

    /**
     * A gateway failure.
     *
     * @param type           the gateway's discriminator
     * @param message        what went wrong
     * @param provider       which provider, when the failure came from one
     * @param providerStatus the provider's own status code
     * @param retryable      <strong>the gateway's verdict</strong>, which the runtime honours
     *                       rather than re-deriving: only the gateway knows whether it already
     *                       failed over, and whether another attempt would hit the same
     *                       unhealthy upstream
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record GatewayError(
            String type,
            String message,
            String provider,
            Integer providerStatus,
            Boolean retryable) {
    }

    /** An embedding result. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EmbeddingResponse(List<List<Double>> embeddings, String provider, String model,
                                    WireUsage usage, WireCost cost) {
    }

    /** A tool invocation result. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ToolResponse(JsonNode result, String provider, String model,
                               WireUsage usage, WireCost cost) {
    }

    /** Gateway health, as reported by its own probe. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record HealthResponse(String status, Map<String, String> providers) {

        public boolean isHealthy() {
            return "UP".equalsIgnoreCase(status);
        }
    }
}
