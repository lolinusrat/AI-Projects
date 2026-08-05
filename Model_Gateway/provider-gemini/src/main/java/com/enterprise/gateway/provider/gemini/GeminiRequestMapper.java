package com.enterprise.gateway.provider.gemini;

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
import java.util.Map;
import java.util.stream.Collectors;

/** Builds a Gemini {@code generateContent} request from a neutral one. */
public class GeminiRequestMapper {

    private final String providerId;
    private final ObjectMapper objectMapper;

    public GeminiRequestMapper(String providerId, ObjectMapper objectMapper) {
        this.providerId = providerId;
        this.objectMapper = objectMapper;
    }

    /** Maps a call to the vendor request. */
    public GeminiWire.GenerateRequest toGenerateRequest(ProviderCall call) {
        InferenceRequest request = call.request();

        String system = request.systemMessages().stream()
                .map(Message::textContent)
                .filter(text -> !text.isBlank())
                .collect(Collectors.joining("\n\n"));

        return new GeminiWire.GenerateRequest(
                toContents(request),
                system.isBlank() ? null
                        : new GeminiWire.Content(null, List.of(GeminiWire.Part.text(system))),
                toTools(request.tools()),
                toToolConfig(request),
                toGenerationConfig(call));
    }

    private List<GeminiWire.Content> toContents(InferenceRequest request) {
        List<GeminiWire.Content> contents = new ArrayList<>();
        for (Message message : request.conversationMessages()) {
            List<GeminiWire.Part> parts = toParts(message);
            if (!parts.isEmpty()) {
                contents.add(new GeminiWire.Content(toRole(message.role()), parts));
            }
        }
        if (contents.isEmpty()) {
            throw ProviderMappingException.request(providerId,
                    "the request has no non-system messages", null);
        }
        return contents;
    }

    private List<GeminiWire.Part> toParts(Message message) {
        List<GeminiWire.Part> parts = new ArrayList<>();
        for (ContentPart part : message.content()) {
            switch (part) {
                case ContentPart.Text text -> {
                    if (!text.text().isEmpty()) {
                        parts.add(GeminiWire.Part.text(text.text()));
                    }
                }
                case ContentPart.Image image -> parts.add(image.uri() != null
                        ? GeminiWire.Part.file(image.mediaType(), image.uri())
                        : GeminiWire.Part.inline(image.mediaType(), image.data()));
                case ContentPart.Audio audio -> parts.add(GeminiWire.Part.inline(audio.mediaType(), audio.data()));
                case ContentPart.ToolCall call -> parts.add(new GeminiWire.Part(null, null, null,
                        new GeminiWire.FunctionCall(call.name(), parseArguments(call.argumentsJson())), null));
                case ContentPart.ToolResult result -> parts.add(new GeminiWire.Part(null, null, null, null,
                        // Matched by name, since this API has no call ids. The neutral
                        // ToolCall id was set to the function name for exactly this reason.
                        new GeminiWire.FunctionResponse(result.toolCallId(),
                                Map.of("result", result.content()))));
            }
        }
        return parts;
    }

    private com.fasterxml.jackson.databind.JsonNode parseArguments(String argumentsJson) {
        try {
            com.fasterxml.jackson.databind.JsonNode node = objectMapper.readTree(argumentsJson);
            return node.isObject() ? node : objectMapper.createObjectNode();
        } catch (Exception e) {
            return objectMapper.createObjectNode();
        }
    }

    private String toRole(Role role) {
        return switch (role) {
            case USER, TOOL -> "user";
            case ASSISTANT -> "model";
            case SYSTEM -> throw new IllegalStateException("system messages are hoisted, not mapped");
        };
    }

    private List<GeminiWire.Tool> toTools(List<ToolDefinition> tools) {
        if (tools.isEmpty()) {
            return null;
        }
        return List.of(new GeminiWire.Tool(tools.stream()
                .map(tool -> new GeminiWire.FunctionDeclaration(
                        tool.name(), tool.description(), tool.parameters()))
                .toList()));
    }

    private GeminiWire.ToolConfig toToolConfig(InferenceRequest request) {
        if (request.tools().isEmpty()) {
            return null;
        }
        return switch (request.toolChoice().mode()) {
            case AUTO -> new GeminiWire.ToolConfig(new GeminiWire.FunctionCallingConfig("AUTO", null));
            case NONE -> new GeminiWire.ToolConfig(new GeminiWire.FunctionCallingConfig("NONE", null));
            case REQUIRED -> new GeminiWire.ToolConfig(new GeminiWire.FunctionCallingConfig("ANY", null));
            case REQUIRED_TOOL -> new GeminiWire.ToolConfig(new GeminiWire.FunctionCallingConfig(
                    "ANY", List.of(request.toolChoice().name())));
        };
    }

    /**
     * Maps sampling controls and the response format.
     *
     * <p>Gemini expresses structured output through {@code responseMimeType} plus
     * {@code responseSchema} on the generation config, rather than as a separate
     * request field — so both JSON modes are native here and neither needs the
     * tool-call emulation the Anthropic adapter uses.
     */
    private GeminiWire.GenerationConfig toGenerationConfig(ProviderCall call) {
        InferenceParameters params = call.request().parameters();
        ResponseFormat format = call.request().responseFormat();

        String mimeType = switch (format.kind()) {
            case TEXT -> null;
            case JSON_OBJECT, JSON_SCHEMA -> "application/json";
        };

        return new GeminiWire.GenerationConfig(
                params.temperature(),
                params.topP(),
                params.topK(),
                call.effectiveMaxOutputTokens(),
                params.stopSequences().isEmpty() ? null : params.stopSequences(),
                params.seed() == null ? null : params.seed().intValue(),
                mimeType,
                format.kind() == ResponseFormat.Kind.JSON_SCHEMA ? format.schema() : null);
    }
}
