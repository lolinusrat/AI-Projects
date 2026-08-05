package com.enterprise.ai.runtime.api.wire;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonRawValue;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;

/**
 * The server side of the wire contract with the Enterprise AI SDK.
 *
 * <p>Kept in one file because it is an interface between two independently
 * deployed components, and a reviewer should be able to read the whole of it at
 * once rather than reconstructing it from a dozen DTO classes.
 *
 * <h2>Who is the tolerant reader</h2>
 *
 * <p>The asymmetry is deliberate and runs opposite on each side. The
 * <em>request</em> types here ignore unknown properties, because a newer SDK may
 * send a field this service has not been taught yet and a 400 would break every
 * application that upgraded its client library first. The <em>response</em> types
 * are free to add fields, because the SDK's response types are the tolerant ones.
 *
 * <p>In short: whoever lags must tolerate. Applications upgrade slowly, so the
 * SDK tolerates new response fields; this service is deployed continuously, so it
 * tolerates new request fields.
 *
 * <h2>What the request cannot say</h2>
 *
 * <p>There is no field for a model, a provider, an endpoint or a prompt version
 * the caller authored. A caller names a {@code promptId} and a
 * {@code modelProfile} — references to things an operator approved. That absence
 * is what makes the governance story hold: an application cannot route around
 * policy through the API, because the API has nowhere to express it.
 */
public final class RuntimeProtocol {

    public static final String CHAT_PATH = "/v1/chat";
    public static final String STREAM_PATH = "/v1/chat/stream";

    private RuntimeProtocol() {
    }

    // ---------------------------------------------------------------- request

    /**
     * A submitted intent.
     *
     * @param prompt          literal prompt text, for ad hoc calls; mutually exclusive with {@code promptId}
     * @param promptId        reference to an approved prompt
     * @param promptVersion   a specific approved version to pin
     * @param variables       values substituted into the resolved template
     * @param systemPrompt    caller-supplied framing, honoured only where the prompt permits it
     * @param messages        conversation turns, oldest first
     * @param modelProfile    the operator-owned profile to execute
     * @param maxOutputTokens caller's ceiling; the profile's still wins if lower
     * @param temperature     caller's preference, subject to the same clamping
     * @param responseSchema  JSON Schema for constrained decoding
     * @param rag             retrieval options
     * @param agentId         reference to a registered agent definition
     * @param approval        approval options
     * @param cacheable       caller's opt-out of the response cache
     * @param evaluate        caller's request for evaluation; policy decides what runs
     * @param context         caller identity, mirroring the headers
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChatPayload(
            String prompt,
            String promptId,
            String promptVersion,
            Map<String, Object> variables,
            String systemPrompt,
            List<WireMessage> messages,
            String modelProfile,
            Integer maxOutputTokens,
            Double temperature,
            JsonNode responseSchema,
            RagOptions rag,
            String agentId,
            ApprovalOptions approval,
            Boolean cacheable,
            Boolean evaluate,
            CallerContext context) {
    }

    /** One conversation turn. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WireMessage(String role, String content) {
    }

    /** @param enabled whether to augment the prompt with retrieved context */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RagOptions(boolean enabled, String query, Integer topK) {
    }

    /** @param required whether a human must approve before execution */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ApprovalOptions(boolean required, String reason) {
    }

    /**
     * Caller identity as asserted in the body.
     *
     * <p>Mirrors the {@code X-Enterprise-AI-*} headers so identity survives
     * body-only logging and replay. It is the <em>least</em> trusted of the
     * identity sources — see
     * {@link com.enterprise.ai.runtime.security.CallerIdentityResolver} for the
     * precedence and why it matters.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CallerContext(
            String traceId,
            String requestId,
            String applicationId,
            String useCase,
            String environment,
            String region,
            String userId,
            String tenantId,
            String sessionId,
            Map<String, String> tags) {
    }

    // --------------------------------------------------------------- response

    /**
     * The answer, with what the runtime decided and what it cost.
     *
     * @param content         the answer text
     * @param structured      raw JSON when a response schema was enforced
     * @param provider        provider the gateway selected
     * @param model           model the gateway selected
     * @param modelProfile    the profile that executed
     * @param promptVersion   the approved version that ran
     * @param usage           token accounting
     * @param cost            money
     * @param finishReason    why generation stopped
     * @param cached          whether this came from the response cache
     * @param evaluationScore score when synchronous evaluation produced one
     * @param metadata        bounded diagnostic annotations
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ChatResult(
            String content,
            // Raw: the runtime carries structured output as opaque JSON text and
            // re-parsing it here would only create a chance to corrupt it.
            @JsonRawValue String structured,
            String provider,
            String model,
            String modelProfile,
            String promptVersion,
            WireUsage usage,
            WireCost cost,
            String finishReason,
            boolean cached,
            Double evaluationScore,
            Map<String, String> metadata) {
    }

    /** Token accounting as the gateway reported it. */
    public record WireUsage(long inputTokens, long outputTokens, long cachedInputTokens) {
    }

    /**
     * Cost.
     *
     * <p>Strings, not JSON numbers. These figures aggregate into per-tenant
     * chargeback and JSON's number type is a double; serialising a decimal as a
     * number loses precision immediately before it reaches the ledger.
     */
    public record WireCost(String inputCost, String outputCost, String currency) {
    }

    // ----------------------------------------------------------------- stream

    /**
     * One server-sent event.
     *
     * @param type         {@code delta}, {@code final} or {@code error}
     * @param text         incremental text, on {@code delta}
     * @param usage        token accounting, on {@code final}
     * @param cost         money, on {@code final}
     * @param finishReason why generation stopped, on {@code final}
     * @param error        the failure, on {@code error}
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record StreamEvent(
            String type,
            String text,
            WireUsage usage,
            WireCost cost,
            String finishReason,
            String provider,
            String model,
            ErrorBody error) {

        public static final String TYPE_DELTA = "delta";
        public static final String TYPE_FINAL = "final";
        public static final String TYPE_ERROR = "error";

        public static StreamEvent delta(String text) {
            return new StreamEvent(TYPE_DELTA, text, null, null, null, null, null, null);
        }
    }

    // ------------------------------------------------------------------ error

    /**
     * The error envelope.
     *
     * <p>The SDK switches on {@code error.type} to produce a typed client-side
     * exception, falling back to the HTTP status when the body is absent or
     * unparseable. Both are always set.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ErrorEnvelope(ErrorBody error) {
    }

    /**
     * @param type    the discriminator, e.g. {@code budget_exceeded}
     * @param message human-readable summary
     * @param details fields the SDK reads for this error type
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ErrorBody(String type, String message, Map<String, Object> details) {
    }
}
