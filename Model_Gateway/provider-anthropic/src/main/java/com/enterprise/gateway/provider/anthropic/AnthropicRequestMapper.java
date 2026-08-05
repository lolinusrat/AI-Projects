package com.enterprise.gateway.provider.anthropic;

import com.enterprise.gateway.common.error.ProviderMappingException;
import com.enterprise.gateway.common.model.ContentPart;
import com.enterprise.gateway.common.model.InferenceParameters;
import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.common.model.Message;
import com.enterprise.gateway.common.model.ResponseFormat;
import com.enterprise.gateway.common.model.Role;
import com.enterprise.gateway.common.model.ToolChoice;
import com.enterprise.gateway.common.model.ToolDefinition;
import com.enterprise.gateway.provider.spi.ProviderCall;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Builds an Anthropic Messages request from a neutral one.
 */
public class AnthropicRequestMapper {

    private final String providerId;
    private final ObjectMapper objectMapper;

    public AnthropicRequestMapper(String providerId, ObjectMapper objectMapper) {
        this.providerId = providerId;
        this.objectMapper = objectMapper;
    }

    /** Maps a call to the vendor request. */
    public AnthropicWire.MessageRequest toMessageRequest(ProviderCall call, boolean stream) {
        InferenceRequest request = call.request();
        InferenceParameters params = request.parameters();

        String system = request.systemMessages().stream()
                .map(Message::textContent)
                .filter(text -> !text.isBlank())
                .collect(Collectors.joining("\n\n"));

        return new AnthropicWire.MessageRequest(
                call.model(),
                // Mandatory here, unlike everywhere else. ProviderCall guarantees a value.
                call.effectiveMaxOutputTokens(),
                toMessages(request),
                system.isBlank() ? null : system,
                params.temperature(),
                params.topP(),
                params.topK(),
                params.stopSequences().isEmpty() ? null : params.stopSequences(),
                stream ? Boolean.TRUE : null,
                toTools(request),
                toToolChoice(request));
    }

    /**
     * Maps the conversation, dropping system messages and merging consecutive turns.
     *
     * <p>Anthropic requires strictly alternating user and assistant roles and
     * rejects two consecutive messages of the same role. That is easy to violate
     * innocently — a caller that appends two tool results as separate turns
     * produces exactly that shape — so consecutive same-role turns are merged
     * rather than passed through to be rejected.
     */
    private List<AnthropicWire.Message> toMessages(InferenceRequest request) {
        List<AnthropicWire.Message> messages = new ArrayList<>();

        for (Message message : request.conversationMessages()) {
            String role = toRole(message.role());
            List<AnthropicWire.ContentBlock> blocks = toBlocks(message);
            if (blocks.isEmpty()) {
                continue;
            }
            if (!messages.isEmpty() && messages.get(messages.size() - 1).role().equals(role)) {
                AnthropicWire.Message previous = messages.remove(messages.size() - 1);
                List<AnthropicWire.ContentBlock> merged = new ArrayList<>(previous.content());
                merged.addAll(blocks);
                messages.add(new AnthropicWire.Message(role, merged));
            } else {
                messages.add(new AnthropicWire.Message(role, blocks));
            }
        }

        if (messages.isEmpty()) {
            throw ProviderMappingException.request(providerId,
                    "the request has no non-system messages, which this API requires", null);
        }
        return messages;
    }

    private List<AnthropicWire.ContentBlock> toBlocks(Message message) {
        List<AnthropicWire.ContentBlock> blocks = new ArrayList<>();
        for (ContentPart part : message.content()) {
            switch (part) {
                case ContentPart.Text text -> {
                    if (!text.text().isEmpty()) {
                        blocks.add(AnthropicWire.ContentBlock.text(text.text()));
                    }
                }
                case ContentPart.Image image -> blocks.add(toImageBlock(image));
                case ContentPart.Audio ignored -> throw ProviderMappingException.request(providerId,
                        "audio input is not supported by the Messages API", null);
                case ContentPart.ToolCall call -> blocks.add(AnthropicWire.ContentBlock.toolUse(
                        call.id(), call.name(), parseArguments(call.argumentsJson())));
                case ContentPart.ToolResult result -> blocks.add(AnthropicWire.ContentBlock.toolResult(
                        result.toolCallId(), result.content(), result.error()));
            }
        }
        return blocks;
    }

    private AnthropicWire.ContentBlock toImageBlock(ContentPart.Image image) {
        if (image.uri() != null) {
            return new AnthropicWire.ContentBlock("image", null,
                    AnthropicWire.ImageSource.url(image.uri()),
                    null, null, null, null, null, null);
        }
        return AnthropicWire.ContentBlock.image(image.mediaType(), image.data());
    }

    /**
     * Parses tool arguments into the object this API expects.
     *
     * <p>Anthropic takes {@code input} as a JSON object, while the neutral model
     * carries arguments as the raw string the model emitted — which occasionally
     * is not valid JSON. An unparseable value becomes an empty object rather
     * than a failed request: the model is being replayed its own earlier turn,
     * and failing the whole conversation over a malformed argument it produced
     * previously helps nobody.
     */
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
            // Tool results are user-role content blocks here, not a distinct role.
            case USER, TOOL -> "user";
            case ASSISTANT -> "assistant";
            case SYSTEM -> throw new IllegalStateException("system messages are hoisted, not mapped");
        };
    }

    /**
     * Declares tools, including the synthetic one that implements structured output.
     *
     * <p>Anthropic has no {@code response_format}. The supported way to force a
     * schema is to declare a single tool whose input schema <em>is</em> the
     * response schema and require it — the model then fills the schema as tool
     * arguments. Emulating it here, rather than refusing, is what lets one
     * neutral structured-output request work identically on every provider.
     */
    private List<AnthropicWire.Tool> toTools(InferenceRequest request) {
        List<AnthropicWire.Tool> tools = new ArrayList<>();
        for (ToolDefinition tool : request.tools()) {
            tools.add(new AnthropicWire.Tool(tool.name(), tool.description(), tool.parameters()));
        }
        if (request.responseFormat().kind() == ResponseFormat.Kind.JSON_SCHEMA) {
            tools.add(new AnthropicWire.Tool(AnthropicResponseMapper.STRUCTURED_OUTPUT_TOOL,
                    "Return the answer in this exact structure.",
                    request.responseFormat().schema()));
        }
        return tools.isEmpty() ? null : tools;
    }

    /**
     * Chooses the tool constraint.
     *
     * <p>Structured output takes precedence over whatever the caller asked for.
     * The schema tool is not optional — it <em>is</em> the response — so it is
     * forced by name. Leaving the caller's {@code AUTO} in place would let the
     * model answer in prose and quietly ignore the schema it was given.
     */
    private AnthropicWire.ToolChoice toToolChoice(InferenceRequest request) {
        if (request.responseFormat().kind() == ResponseFormat.Kind.JSON_SCHEMA) {
            return AnthropicWire.ToolChoice.named(AnthropicResponseMapper.STRUCTURED_OUTPUT_TOOL);
        }
        if (request.tools().isEmpty()) {
            return null;
        }
        return switch (request.toolChoice().mode()) {
            case AUTO -> AnthropicWire.ToolChoice.AUTO;
            case NONE -> AnthropicWire.ToolChoice.NONE;
            case REQUIRED -> AnthropicWire.ToolChoice.ANY;
            case REQUIRED_TOOL -> AnthropicWire.ToolChoice.named(request.toolChoice().name());
        };
    }
}
