package com.enterprise.gateway.common.model;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * One element of a message's content.
 *
 * <p>Modelling content as a list of parts rather than a string is what lets the
 * same neutral request carry a vision prompt, a tool call and a tool result
 * without a provider-specific escape hatch. A text-only conversation is simply
 * one {@link Text} part per message.
 *
 * <p>The hierarchy is sealed: adding a modality is a deliberate change that the
 * compiler then forces every adapter's {@code switch} to account for, rather
 * than a field that six adapters silently ignore.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "type")
@JsonSubTypes({
        @JsonSubTypes.Type(value = ContentPart.Text.class, name = "text"),
        @JsonSubTypes.Type(value = ContentPart.Image.class, name = "image"),
        @JsonSubTypes.Type(value = ContentPart.Audio.class, name = "audio"),
        @JsonSubTypes.Type(value = ContentPart.ToolCall.class, name = "tool_call"),
        @JsonSubTypes.Type(value = ContentPart.ToolResult.class, name = "tool_result")
})
public sealed interface ContentPart {

    /** Plain text. */
    record Text(String text) implements ContentPart {

        public Text {
            Objects.requireNonNull(text, "text must not be null");
        }
    }

    /**
     * An image, supplied either inline or by reference.
     *
     * <p>Exactly one of {@code data} and {@code uri} is set. Providers differ on
     * which they accept — Anthropic takes base64 inline, Gemini prefers a file
     * URI for anything large — so the neutral model carries both and each
     * adapter rejects, or uploads for, the form it cannot use.
     *
     * @param mediaType IANA media type, e.g. {@code image/png}
     * @param data      base64-encoded bytes, or {@code null} when {@code uri} is set
     * @param uri       location of the image, or {@code null} when {@code data} is set
     */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    record Image(String mediaType, @Nullable String data, @Nullable String uri) implements ContentPart {

        public Image {
            Objects.requireNonNull(mediaType, "mediaType must not be null");
            if ((data == null) == (uri == null)) {
                throw new IllegalArgumentException("exactly one of data or uri must be set on an image part");
            }
        }

        public static Image inline(String mediaType, String base64) {
            return new Image(mediaType, base64, null);
        }

        public static Image at(String mediaType, String uri) {
            return new Image(mediaType, null, uri);
        }
    }

    /**
     * Audio input, always inline.
     *
     * @param mediaType IANA media type, e.g. {@code audio/wav}
     * @param data      base64-encoded bytes
     */
    record Audio(String mediaType, String data) implements ContentPart {

        public Audio {
            Objects.requireNonNull(mediaType, "mediaType must not be null");
            Objects.requireNonNull(data, "data must not be null");
        }
    }

    /**
     * A tool invocation chosen by the model.
     *
     * <p>{@code argumentsJson} stays a string rather than a parsed tree on
     * purpose: it arrives fragmented across streaming deltas, and models
     * occasionally emit JSON that does not parse. Keeping it raw means the
     * gateway can hand back what the model actually said instead of failing the
     * whole response inside a mapper.
     *
     * @param id            provider-assigned call id, echoed back on the matching result
     * @param name          the tool the model chose
     * @param argumentsJson JSON object of arguments, as emitted by the model
     */
    record ToolCall(String id, String name, String argumentsJson) implements ContentPart {

        public ToolCall {
            Objects.requireNonNull(id, "id must not be null");
            Objects.requireNonNull(name, "name must not be null");
            argumentsJson = argumentsJson == null ? "{}" : argumentsJson;
        }
    }

    /**
     * The result of executing a tool, fed back to the model on the next turn.
     *
     * @param toolCallId the {@link ToolCall#id()} this answers
     * @param content    the tool's output, rendered as text
     * @param error      whether the tool failed; providers that distinguish this signal it to the model
     */
    record ToolResult(String toolCallId, String content, boolean error) implements ContentPart {

        public ToolResult {
            Objects.requireNonNull(toolCallId, "toolCallId must not be null");
            Objects.requireNonNull(content, "content must not be null");
        }

        public static ToolResult of(String toolCallId, String content) {
            return new ToolResult(toolCallId, content, false);
        }
    }
}
