package com.enterprise.gateway.provider.ollama;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import org.springframework.lang.Nullable;

/**
 * The Ollama native chat API wire format.
 *
 * <p>Ollama also exposes an OpenAI-compatible endpoint, and using it would have
 * let this adapter be three lines like the vLLM one. The native API is used
 * instead because the compatibility layer drops the things that make a
 * self-hosted deployment worth operating: {@code prompt_eval_count} and
 * {@code eval_count} are the only token accounting available, and the
 * {@code options} block is where a self-hosted model's real knobs live.
 *
 * <p>Streaming is newline-delimited JSON rather than SSE — the same objects as
 * the blocking response, one per line, with {@code done} marking the last.
 */
public final class OllamaWire {

    /** Path of the chat endpoint. */
    public static final String CHAT_PATH = "/api/chat";

    /** Path of the embeddings endpoint. */
    public static final String EMBED_PATH = "/api/embed";

    /** Path of the local model listing, used by the liveness probe. */
    public static final String TAGS_PATH = "/api/tags";

    private OllamaWire() {
    }

    // ---------------------------------------------------------------- request

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ChatRequest(
            String model,
            List<Message> messages,
            boolean stream,
            @Nullable List<Tool> tools,
            @Nullable JsonNode format,
            @Nullable Options options) {
    }

    /**
     * One message.
     *
     * <p>Images are a sibling array of bare base64 strings rather than content
     * parts, so a multimodal turn is a single message with both fields set.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Message(
            String role,
            @Nullable String content,
            @Nullable List<String> images,
            @Nullable List<ToolCall> tool_calls) {

        public static Message text(String role, String content) {
            return new Message(role, content, null, null);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ToolCall(@Nullable FunctionCall function) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record FunctionCall(@Nullable String name, @Nullable JsonNode arguments) {
    }

    public record Tool(String type, Function function) {

        public static Tool of(String name, String description, JsonNode parameters) {
            return new Tool("function", new Function(name, description, parameters));
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Function(String name, @Nullable String description, @Nullable JsonNode parameters) {
    }

    /** Sampling controls. Ollama nests these rather than putting them at the top level. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Options(
            @Nullable Double temperature,
            @Nullable Double top_p,
            @Nullable Integer top_k,
            @Nullable Integer num_predict,
            @Nullable List<String> stop,
            @Nullable Long seed) {
    }

    // --------------------------------------------------------------- response

    /**
     * A chat response, and also one streaming frame.
     *
     * <p>The same shape serves both: streaming frames carry a partial
     * {@code message.content} with {@code done} false, and the final frame
     * carries {@code done} true plus the token counts.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ChatResponse(
            @Nullable String model,
            @Nullable String created_at,
            @Nullable Message message,
            @Nullable Boolean done,
            @Nullable String done_reason,
            @Nullable Integer prompt_eval_count,
            @Nullable Integer eval_count,
            @Nullable Long total_duration) {

        public boolean isDone() {
            return Boolean.TRUE.equals(done);
        }
    }

    // ------------------------------------------------------------- embeddings

    public record EmbedRequest(String model, List<String> input) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record EmbedResponse(
            @Nullable String model,
            @Nullable List<float[]> embeddings,
            @Nullable Integer prompt_eval_count) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record TagList(@Nullable List<JsonNode> models) {
    }
}
