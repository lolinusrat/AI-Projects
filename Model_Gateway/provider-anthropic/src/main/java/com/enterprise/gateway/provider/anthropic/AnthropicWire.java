package com.enterprise.gateway.provider.anthropic;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.JsonNode;
import java.util.List;
import org.springframework.lang.Nullable;

/**
 * The Anthropic Messages API wire format.
 *
 * <p>Structurally the furthest of the four from OpenAI's, in three ways that
 * each force real work in the mapper rather than a rename:
 *
 * <ul>
 *   <li><strong>There is no system role.</strong> System instructions are a
 *       top-level {@code system} field, so the mapper hoists them out of the
 *       message list.
 *   <li><strong>Content is always blocks.</strong> Tool calls and tool results
 *       are content blocks inside a message, not sibling fields, which happens
 *       to match this gateway's own model more closely than OpenAI's does.
 *   <li><strong>{@code max_tokens} is mandatory.</strong> A request without it is
 *       rejected, which is why {@code ProviderCall.effectiveMaxOutputTokens()}
 *       always produces a value.
 * </ul>
 */
public final class AnthropicWire {

    /** Path of the messages endpoint, relative to the deployment base URL. */
    public static final String MESSAGES_PATH = "/v1/messages";

    /** Header carrying the API key. Anthropic does not use {@code Authorization}. */
    public static final String API_KEY_HEADER = "x-api-key";

    /** Header pinning the API version. Required on every request. */
    public static final String VERSION_HEADER = "anthropic-version";

    /** The version this adapter is written against. */
    public static final String API_VERSION = "2023-06-01";

    private AnthropicWire() {
    }

    // ---------------------------------------------------------------- request

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record MessageRequest(
            String model,
            int max_tokens,
            List<Message> messages,
            @Nullable String system,
            @Nullable Double temperature,
            @Nullable Double top_p,
            @Nullable Integer top_k,
            @Nullable List<String> stop_sequences,
            @Nullable Boolean stream,
            @Nullable List<Tool> tools,
            @Nullable ToolChoice tool_choice) {
    }

    public record Message(String role, List<ContentBlock> content) {
    }

    /**
     * A content block, in both directions.
     *
     * <p>One record covering every block type rather than a sealed hierarchy:
     * the type set is the vendor's to change, and a permissive record lets an
     * unrecognised block deserialise into something inspectable instead of
     * failing the whole response.
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ContentBlock(
            String type,
            @Nullable String text,
            @Nullable ImageSource source,
            @Nullable String id,
            @Nullable String name,
            @Nullable JsonNode input,
            @Nullable String tool_use_id,
            @Nullable Object content,
            @Nullable Boolean is_error) {

        public static ContentBlock text(String text) {
            return new ContentBlock("text", text, null, null, null, null, null, null, null);
        }

        public static ContentBlock image(String mediaType, String base64) {
            return new ContentBlock("image", null, ImageSource.base64(mediaType, base64),
                    null, null, null, null, null, null);
        }

        public static ContentBlock toolUse(String id, String name, JsonNode input) {
            return new ContentBlock("tool_use", null, null, id, name, input, null, null, null);
        }

        public static ContentBlock toolResult(String toolUseId, String content, boolean isError) {
            return new ContentBlock("tool_result", null, null, null, null, null,
                    toolUseId, content, isError ? Boolean.TRUE : null);
        }
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ImageSource(String type, @Nullable String media_type,
                              @Nullable String data, @Nullable String url) {

        public static ImageSource base64(String mediaType, String data) {
            return new ImageSource("base64", mediaType, data, null);
        }

        public static ImageSource url(String url) {
            return new ImageSource("url", null, null, url);
        }
    }

    public record Tool(String name, @Nullable String description, JsonNode input_schema) {
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record ToolChoice(String type, @Nullable String name) {

        public static final ToolChoice AUTO = new ToolChoice("auto", null);
        public static final ToolChoice ANY = new ToolChoice("any", null);
        public static final ToolChoice NONE = new ToolChoice("none", null);

        public static ToolChoice named(String name) {
            return new ToolChoice("tool", name);
        }
    }

    // --------------------------------------------------------------- response

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MessageResponse(
            @Nullable String id,
            @Nullable String type,
            @Nullable String role,
            @Nullable List<ContentBlock> content,
            @Nullable String model,
            @Nullable String stop_reason,
            @Nullable String stop_sequence,
            @Nullable Usage usage) {
    }

    /**
     * Token accounting.
     *
     * <p>The critical difference from OpenAI: {@code input_tokens}
     * <strong>excludes</strong> {@code cache_read_input_tokens}. They are
     * siblings, not a subset. Mapping them across without adding the cache reads
     * back into the input total under-reports input tokens by exactly the amount
     * a cache saved — which grows with how well caching is working, so the error
     * is largest on the traffic that matters most.
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Usage(
            @Nullable Integer input_tokens,
            @Nullable Integer output_tokens,
            @Nullable Integer cache_creation_input_tokens,
            @Nullable Integer cache_read_input_tokens) {
    }

    // -------------------------------------------------------------- streaming

    /** Event names Anthropic sends on the SSE {@code event:} field. */
    public static final class Events {

        public static final String MESSAGE_START = "message_start";
        public static final String CONTENT_BLOCK_START = "content_block_start";
        public static final String CONTENT_BLOCK_DELTA = "content_block_delta";
        public static final String CONTENT_BLOCK_STOP = "content_block_stop";
        public static final String MESSAGE_DELTA = "message_delta";
        public static final String MESSAGE_STOP = "message_stop";
        public static final String PING = "ping";
        public static final String ERROR = "error";

        private Events() {
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record StreamEvent(
            @Nullable String type,
            @Nullable MessageResponse message,
            @Nullable Integer index,
            @Nullable ContentBlock content_block,
            @Nullable Delta delta,
            @Nullable Usage usage,
            @Nullable ErrorBody error) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Delta(
            @Nullable String type,
            @Nullable String text,
            @Nullable String partial_json,
            @Nullable String stop_reason,
            @Nullable String stop_sequence) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ErrorBody(@Nullable String type, @Nullable String message) {
    }
}
