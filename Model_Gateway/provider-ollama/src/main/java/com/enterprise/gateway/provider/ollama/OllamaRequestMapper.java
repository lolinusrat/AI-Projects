package com.enterprise.gateway.provider.ollama;

import com.enterprise.gateway.common.error.ProviderMappingException;
import com.enterprise.gateway.common.model.ContentPart;
import com.enterprise.gateway.common.model.InferenceParameters;
import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.common.model.Message;
import com.enterprise.gateway.common.model.ResponseFormat;
import com.enterprise.gateway.common.model.Role;
import com.enterprise.gateway.common.model.ToolDefinition;
import com.enterprise.gateway.provider.spi.ProviderCall;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;

/** Builds an Ollama chat request from a neutral one. */
public class OllamaRequestMapper {

    private final String providerId;
    private final ObjectMapper objectMapper;

    public OllamaRequestMapper(String providerId, ObjectMapper objectMapper) {
        this.providerId = providerId;
        this.objectMapper = objectMapper;
    }

    /** Maps a call to the vendor request. */
    public OllamaWire.ChatRequest toChatRequest(ProviderCall call, boolean stream) {
        InferenceRequest request = call.request();

        return new OllamaWire.ChatRequest(
                call.model(),
                toMessages(request),
                stream,
                toTools(request.tools()),
                toFormat(request.responseFormat()),
                toOptions(call));
    }

    /**
     * Maps messages, keeping the system role in place.
     *
     * <p>Unlike Anthropic and Gemini, Ollama accepts a {@code system} role in the
     * message list, so no hoisting is needed and message order is preserved
     * exactly as the caller sent it.
     */
    private List<OllamaWire.Message> toMessages(InferenceRequest request) {
        List<OllamaWire.Message> messages = new ArrayList<>();
        for (Message message : request.messages()) {
            StringBuilder text = new StringBuilder();
            List<String> images = new ArrayList<>();

            for (ContentPart part : message.content()) {
                switch (part) {
                    case ContentPart.Text value -> text.append(value.text());
                    case ContentPart.Image image -> {
                        if (image.data() == null) {
                            throw ProviderMappingException.request(providerId,
                                    "this API accepts inline images only, not a URI", null);
                        }
                        images.add(image.data());
                    }
                    case ContentPart.Audio ignored -> throw ProviderMappingException.request(providerId,
                            "audio input is not supported", null);
                    case ContentPart.ToolCall call -> text.append(call.argumentsJson());
                    case ContentPart.ToolResult result -> text.append(result.content());
                }
            }

            messages.add(new OllamaWire.Message(
                    toRole(message.role()),
                    text.toString(),
                    images.isEmpty() ? null : images,
                    null));
        }
        return messages;
    }

    private String toRole(Role role) {
        return switch (role) {
            case SYSTEM -> "system";
            case USER -> "user";
            case ASSISTANT -> "assistant";
            case TOOL -> "tool";
        };
    }

    private List<OllamaWire.Tool> toTools(List<ToolDefinition> tools) {
        if (tools.isEmpty()) {
            return null;
        }
        return tools.stream()
                .map(tool -> OllamaWire.Tool.of(tool.name(), tool.description(), tool.parameters()))
                .toList();
    }

    /**
     * Maps the response format.
     *
     * <p>Ollama overloads one {@code format} field: the string {@code "json"} for
     * free-form JSON, or a whole JSON Schema object for constrained decoding.
     * Both are expressed as a JSON node, which is why the wire type is
     * {@code JsonNode} rather than {@code String}.
     */
    private com.fasterxml.jackson.databind.JsonNode toFormat(ResponseFormat format) {
        return switch (format.kind()) {
            case TEXT -> null;
            case JSON_OBJECT -> objectMapper.getNodeFactory().textNode("json");
            case JSON_SCHEMA -> format.schema();
        };
    }

    private OllamaWire.Options toOptions(ProviderCall call) {
        InferenceParameters params = call.request().parameters();
        return new OllamaWire.Options(
                params.temperature(),
                params.topP(),
                params.topK(),
                call.effectiveMaxOutputTokens(),
                params.stopSequences().isEmpty() ? null : params.stopSequences(),
                params.seed());
    }
}
