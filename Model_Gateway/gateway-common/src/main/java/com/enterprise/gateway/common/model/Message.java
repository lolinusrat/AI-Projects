package com.enterprise.gateway.common.model;

import java.util.List;
import java.util.Objects;

/**
 * A single turn in a conversation.
 *
 * @param role    who produced the content
 * @param content the parts making up the turn, in order
 */
public record Message(Role role, List<ContentPart> content) {

    public Message {
        Objects.requireNonNull(role, "role must not be null");
        Objects.requireNonNull(content, "content must not be null");
        content = List.copyOf(content);
    }

    public static Message system(String text) {
        return text(Role.SYSTEM, text);
    }

    public static Message user(String text) {
        return text(Role.USER, text);
    }

    public static Message assistant(String text) {
        return text(Role.ASSISTANT, text);
    }

    public static Message text(Role role, String text) {
        return new Message(role, List.of(new ContentPart.Text(text)));
    }

    public static Message of(Role role, ContentPart... parts) {
        return new Message(role, List.of(parts));
    }

    /**
     * The message's text parts concatenated, ignoring every other modality.
     *
     * <p>For logging, token estimation and providers with no multimodal support.
     * Never use it to build a provider request for a model that does support
     * images — that silently drops the attachment.
     */
    public String textContent() {
        StringBuilder sb = new StringBuilder();
        for (ContentPart part : content) {
            if (part instanceof ContentPart.Text t) {
                sb.append(t.text());
            }
        }
        return sb.toString();
    }

    /** The tool calls in this message, empty for anything but an assistant turn that used tools. */
    public List<ContentPart.ToolCall> toolCalls() {
        return content.stream()
                .filter(ContentPart.ToolCall.class::isInstance)
                .map(ContentPart.ToolCall.class::cast)
                .toList();
    }

    /** Whether this message carries anything a text-only provider cannot represent. */
    public boolean isMultimodal() {
        return content.stream().anyMatch(p -> p instanceof ContentPart.Image || p instanceof ContentPart.Audio);
    }
}
