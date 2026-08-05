package com.enterprise.gateway.provider.openai;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.springframework.lang.Nullable;

/**
 * The OpenAI chat-completions wire format.
 *
 * <p>Kept in one file deliberately. This is a contract with an external system,
 * and a reviewer checking it against OpenAI's published schema should be able to
 * read the whole of it at once rather than reconstructing it from twenty DTO
 * files. The same reasoning applies to each vendor's wire class.
 *
 * <p>Response types are {@link JsonIgnoreProperties} with {@code ignoreUnknown}
 * because the vendor adds fields on their schedule, not ours. A tolerant reader
 * survives that; a strict one turns every OpenAI feature launch into an
 * outage in this gateway.
 *
 * <p>Field names are snake_case to match the wire exactly. Renaming them to Java
 * conventions would need an annotation on every field, and every missing
 * annotation would be a silent mapping bug rather than a compile error.
 */
public final class OpenAIWire {

    /** Path of the chat-completions endpoint, relative to the deployment base URL. */
    public static final String CHAT_PATH = "/chat/completions";

    /** Path of the embeddings endpoint. */
    public static final String EMBEDDINGS_PATH = "/embeddings";

    /** Path of the model listing, used by the liveness probe. */
    public static final String MODELS_PATH = "/models";

    private OpenAIWire() {
    }

    // ---------------------------------------------------------------- request

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ChatRequest(
            String model,
            List<Message> messages,
            @Nullable Integer max_completion_tokens,
            @Nullable Double temperature,
            @Nullable Double top_p,
            @Nullable List<String> stop,
            @Nullable Long seed,
            @Nullable Double presence_penalty,
            @Nullable Double frequency_penalty,
            @Nullable Boolean stream,
            @Nullable StreamOptions stream_options,
            @Nullable List<Tool> tools,
            @Nullable Object tool_choice,
            @Nullable ResponseFormat response_format,
            @Nullable String reasoning_effort) {
    }

    /**
     * Asks for usage on a streamed response.
     *
     * <p>Without this, an OpenAI stream reports no token counts at all and every
     * streamed request costs zero as far as any downstream accounting can tell.
     * The gateway always sets it.
     */
    public record StreamOptions(boolean include_usage) {

        public static final StreamOptions WITH_USAGE = new StreamOptions(true);
    }

    /**
     * One message.
     *
     * <p>{@code content} is {@link Object} because the vendor accepts either a
     * plain string or an array of typed parts, and uses the string form for
     * ordinary text. Sending the array form for text-only messages is accepted
     * by OpenAI itself but rejected by several OpenAI-compatible servers, so the
     * adapter emits whichever the message actually needs.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Message(
            String role,
            @Nullable Object content,
            @Nullable List<ToolCall> tool_calls,
            @Nullable String tool_call_id) {

        public static Message text(String role, String content) {
            return new Message(role, content, null, null);
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ContentPart(String type, @Nullable String text, @Nullable ImageUrl image_url) {

        public static ContentPart text(String text) {
            return new ContentPart("text", text, null);
        }

        public static ContentPart image(String url) {
            return new ContentPart("image_url", null, new ImageUrl(url, "auto"));
        }
    }

    public record ImageUrl(String url, String detail) {
    }

    public record Tool(String type, Function function) {

        public static Tool of(String name, String description, JsonNode parameters) {
            return new Tool("function", new Function(name, description, parameters));
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Function(String name, @Nullable String description, @Nullable JsonNode parameters) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ResponseFormat(String type, @Nullable JsonSchema json_schema) {

        public static final ResponseFormat JSON_OBJECT = new ResponseFormat("json_object", null);

        public static ResponseFormat schema(String name, JsonNode schema, boolean strict) {
            return new ResponseFormat("json_schema", new JsonSchema(name, schema, strict));
        }
    }

    public record JsonSchema(String name, JsonNode schema, boolean strict) {
    }

    // --------------------------------------------------------------- response

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChatResponse(
            @Nullable String id,
            @Nullable String model,
            @Nullable List<Choice> choices,
            @Nullable Usage usage) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Choice(int index, @Nullable ResponseMessage message, @Nullable String finish_reason) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ResponseMessage(
            @Nullable String role,
            @Nullable String content,
            @Nullable List<ToolCall> tool_calls) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ToolCall(
            @Nullable Integer index,
            @Nullable String id,
            @Nullable String type,
            @Nullable FunctionCall function) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record FunctionCall(@Nullable String name, @Nullable String arguments) {
    }

    /**
     * Token accounting.
     *
     * <p>{@code prompt_tokens} <em>includes</em> the cached portion reported in
     * {@code prompt_tokens_details}, and {@code completion_tokens} includes
     * reasoning. That nesting matches the gateway's own {@code TokenUsage}
     * invariants, so the mapping is a rename rather than an arithmetic
     * adjustment — unlike Anthropic's, which is not.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Usage(
            @Nullable Integer prompt_tokens,
            @Nullable Integer completion_tokens,
            @Nullable Integer total_tokens,
            @Nullable PromptTokensDetails prompt_tokens_details,
            @Nullable CompletionTokensDetails completion_tokens_details) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PromptTokensDetails(@Nullable Integer cached_tokens) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CompletionTokensDetails(@Nullable Integer reasoning_tokens) {
    }

    // -------------------------------------------------------------- streaming

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChatChunk(
            @Nullable String id,
            @Nullable String model,
            @Nullable List<ChunkChoice> choices,
            @Nullable Usage usage) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChunkChoice(int index, @Nullable Delta delta, @Nullable String finish_reason) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Delta(
            @Nullable String role,
            @Nullable String content,
            @Nullable List<ToolCall> tool_calls) {
    }

    // ------------------------------------------------------------- embeddings

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record EmbeddingRequest(String model, List<String> input, @Nullable Integer dimensions) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EmbeddingResponse(
            @Nullable List<EmbeddingData> data,
            @Nullable String model,
            @Nullable Usage usage) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EmbeddingData(int index, @Nullable float[] embedding) {
    }

    // ------------------------------------------------------------------ misc

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ModelList(@Nullable List<Map<String, Object>> data) {
    }
}
