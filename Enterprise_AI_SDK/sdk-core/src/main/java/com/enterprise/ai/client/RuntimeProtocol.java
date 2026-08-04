package com.enterprise.ai.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.springframework.lang.Nullable;

/**
 * The wire contract between the SDK and the Enterprise AI Runtime Service.
 *
 * <p>Kept in one file on purpose: this is an interface between two independently
 * deployed components, and a reviewer should be able to read the whole of it at
 * once rather than reconstructing it from a dozen DTO classes.
 *
 * <p>Response types are annotated {@link JsonIgnoreProperties} with
 * {@code ignoreUnknown} so the runtime service can add fields without breaking
 * every application that has not yet upgraded its SDK — the SDK is the component
 * that lags, so it must be the tolerant reader.
 */
public final class RuntimeProtocol {

    /** Path of the blocking completion endpoint. */
    public static final String CHAT_PATH = "/v1/chat";

    /** Path of the server-sent-events streaming endpoint. */
    public static final String STREAM_PATH = "/v1/chat/stream";

    private RuntimeProtocol() {
    }

    // ---------------------------------------------------------------- request

    /**
     * A submitted intent.
     *
     * <p>Every field here is a <em>reference</em> or a preference, never a
     * resolved decision: a prompt id rather than prompt text, a model profile
     * rather than a model. The runtime service resolves those against approved
     * control-plane configuration, so the caller cannot route around policy by
     * naming a model or supplying its own prompt version.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ChatPayload(
            @Nullable String prompt,
            @Nullable String promptId,
            @Nullable String promptVersion,
            Map<String, Object> variables,
            @Nullable String systemPrompt,
            List<WireMessage> messages,
            @Nullable String modelProfile,
            @Nullable Integer maxOutputTokens,
            @Nullable Double temperature,
            @Nullable JsonNode responseSchema,
            @Nullable RagOptions rag,
            @Nullable String agentId,
            @Nullable ApprovalOptions approval,
            @Nullable Boolean cacheable,
            @Nullable Boolean evaluate,
            CallerContext context) {
    }

    /** One conversation turn, with the role rendered as the SDK's enum name. */
    public record WireMessage(String role, String content) {
    }

    /**
     * @param enabled whether to augment the prompt with retrieved context
     * @param query   retrieval query when it differs from the prompt
     * @param topK    number of documents to retrieve
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record RagOptions(boolean enabled, @Nullable String query, @Nullable Integer topK) {
    }

    /**
     * @param required whether a human must approve before execution
     * @param reason   justification shown to the reviewer
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ApprovalOptions(boolean required, @Nullable String reason) {
    }

    /** Caller identity, mirroring the headers so it survives body-only logging and replay. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record CallerContext(
            String traceId,
            String requestId,
            String applicationId,
            String useCase,
            String environment,
            String region,
            @Nullable String userId,
            @Nullable String tenantId,
            @Nullable String sessionId,
            Map<String, String> tags) {
    }

    // --------------------------------------------------------------- response

    /** The runtime service's answer, including what it decided and what it cost. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChatResult(
            String content,
            @Nullable JsonNode structured,
            @Nullable String provider,
            @Nullable String model,
            @Nullable String modelProfile,
            @Nullable String promptVersion,
            @Nullable WireUsage usage,
            @Nullable WireCost cost,
            @Nullable String finishReason,
            boolean cached,
            @Nullable Double evaluationScore,
            @Nullable Map<String, String> metadata) {
    }

    /** Token accounting as reported by the gateway. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WireUsage(long inputTokens, long outputTokens, long cachedInputTokens) {
    }

    /**
     * Cost as computed by the platform's price catalog.
     *
     * <p>Amounts are strings on the wire so no precision is lost to JSON's
     * double-based number type before they reach a chargeback ledger.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WireCost(String inputCost, String outputCost, String currency) {
    }

    // ------------------------------------------------------------------ stream

    /**
     * One server-sent event on the streaming endpoint.
     *
     * @param type  {@code delta}, {@code final} or {@code error}
     * @param text  incremental text, on {@code delta} events
     * @param usage token accounting, on the {@code final} event
     * @param cost  cost, on the {@code final} event
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StreamEvent(
            String type,
            @Nullable String text,
            @Nullable WireUsage usage,
            @Nullable WireCost cost,
            @Nullable String finishReason,
            @Nullable String provider,
            @Nullable String model,
            @Nullable JsonNode error) {

        public static final String TYPE_DELTA = "delta";
        public static final String TYPE_FINAL = "final";
        public static final String TYPE_ERROR = "error";
    }
}
