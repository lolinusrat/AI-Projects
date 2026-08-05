package com.enterprise.gateway.provider.bedrock;

import com.enterprise.gateway.common.error.ProviderMappingException;
import com.enterprise.gateway.common.model.ContentPart;
import com.enterprise.gateway.common.model.InferenceParameters;
import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.common.model.Message;
import com.enterprise.gateway.common.model.Role;
import com.enterprise.gateway.provider.spi.ProviderCall;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import software.amazon.awssdk.core.SdkBytes;
import software.amazon.awssdk.core.document.Document;
import software.amazon.awssdk.services.bedrockruntime.model.ContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ConversationRole;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ConverseStreamRequest;
import software.amazon.awssdk.services.bedrockruntime.model.ImageBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ImageFormat;
import software.amazon.awssdk.services.bedrockruntime.model.ImageSource;
import software.amazon.awssdk.services.bedrockruntime.model.InferenceConfiguration;
import software.amazon.awssdk.services.bedrockruntime.model.SystemContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.Tool;
import software.amazon.awssdk.services.bedrockruntime.model.ToolConfiguration;
import software.amazon.awssdk.services.bedrockruntime.model.ToolInputSchema;
import software.amazon.awssdk.services.bedrockruntime.model.ToolResultBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ToolResultContentBlock;
import software.amazon.awssdk.services.bedrockruntime.model.ToolResultStatus;
import software.amazon.awssdk.services.bedrockruntime.model.ToolSpecification;
import software.amazon.awssdk.services.bedrockruntime.model.ToolUseBlock;

/**
 * Builds a Bedrock Converse request from a neutral one.
 *
 * <p>Converse is Bedrock's model-agnostic API, and using it is what keeps this
 * adapter to one implementation. The alternative, {@code InvokeModel}, takes
 * each vendor's native payload as an opaque blob — which would mean writing an
 * Anthropic mapper, a Llama mapper and a Mistral mapper inside the Bedrock
 * adapter, and rewriting them whenever AWS onboarded a new family.
 */
public class BedrockRequestMapper {

    private final String providerId;
    private final ObjectMapper objectMapper;

    public BedrockRequestMapper(String providerId, ObjectMapper objectMapper) {
        this.providerId = providerId;
        this.objectMapper = objectMapper;
    }

    /** Maps a call to a blocking Converse request. */
    public ConverseRequest toConverseRequest(ProviderCall call) {
        InferenceRequest request = call.request();
        ConverseRequest.Builder builder = ConverseRequest.builder()
                .modelId(call.model())
                .messages(toMessages(request))
                .inferenceConfig(toInferenceConfig(call));

        List<SystemContentBlock> system = toSystem(request);
        if (!system.isEmpty()) {
            builder.system(system);
        }
        ToolConfiguration tools = toToolConfiguration(request);
        if (tools != null) {
            builder.toolConfig(tools);
        }
        return builder.build();
    }

    /** Maps a call to a streaming Converse request. */
    public ConverseStreamRequest toConverseStreamRequest(ProviderCall call) {
        InferenceRequest request = call.request();
        ConverseStreamRequest.Builder builder = ConverseStreamRequest.builder()
                .modelId(call.model())
                .messages(toMessages(request))
                .inferenceConfig(toInferenceConfig(call));

        List<SystemContentBlock> system = toSystem(request);
        if (!system.isEmpty()) {
            builder.system(system);
        }
        ToolConfiguration tools = toToolConfiguration(request);
        if (tools != null) {
            builder.toolConfig(tools);
        }
        return builder.build();
    }

    private List<SystemContentBlock> toSystem(InferenceRequest request) {
        return request.systemMessages().stream()
                .map(Message::textContent)
                .filter(text -> !text.isBlank())
                .map(text -> SystemContentBlock.builder().text(text).build())
                .toList();
    }

    private List<software.amazon.awssdk.services.bedrockruntime.model.Message> toMessages(
            InferenceRequest request) {
        List<software.amazon.awssdk.services.bedrockruntime.model.Message> messages = new ArrayList<>();

        for (Message message : request.conversationMessages()) {
            List<ContentBlock> blocks = toBlocks(message);
            if (blocks.isEmpty()) {
                continue;
            }
            ConversationRole role = toRole(message.role());
            // Converse rejects consecutive same-role turns, as Anthropic does.
            if (!messages.isEmpty() && messages.get(messages.size() - 1).role() == role) {
                var previous = messages.remove(messages.size() - 1);
                List<ContentBlock> merged = new ArrayList<>(previous.content());
                merged.addAll(blocks);
                messages.add(software.amazon.awssdk.services.bedrockruntime.model.Message.builder()
                        .role(role).content(merged).build());
            } else {
                messages.add(software.amazon.awssdk.services.bedrockruntime.model.Message.builder()
                        .role(role).content(blocks).build());
            }
        }

        if (messages.isEmpty()) {
            throw ProviderMappingException.request(providerId,
                    "the request has no non-system messages, which Converse requires", null);
        }
        return messages;
    }

    private List<ContentBlock> toBlocks(Message message) {
        List<ContentBlock> blocks = new ArrayList<>();
        for (ContentPart part : message.content()) {
            switch (part) {
                case ContentPart.Text text -> {
                    if (!text.text().isEmpty()) {
                        blocks.add(ContentBlock.fromText(text.text()));
                    }
                }
                case ContentPart.Image image -> blocks.add(toImageBlock(image));
                case ContentPart.Audio ignored -> throw ProviderMappingException.request(providerId,
                        "audio input is not supported by Converse", null);
                case ContentPart.ToolCall call -> blocks.add(ContentBlock.fromToolUse(ToolUseBlock.builder()
                        .toolUseId(call.id())
                        .name(call.name())
                        .input(toDocument(call.argumentsJson()))
                        .build()));
                case ContentPart.ToolResult result -> blocks.add(ContentBlock.fromToolResult(
                        ToolResultBlock.builder()
                                .toolUseId(result.toolCallId())
                                .content(ToolResultContentBlock.fromText(result.content()))
                                .status(result.error() ? ToolResultStatus.ERROR : ToolResultStatus.SUCCESS)
                                .build()));
            }
        }
        return blocks;
    }

    /**
     * Maps an image to a Converse image block.
     *
     * <p>Converse takes raw bytes and a format enum, not a media type and not
     * base64 — so the gateway's base64 payload is decoded here. It also accepts
     * only four formats, and anything else is rejected up front rather than sent
     * to fail server-side.
     */
    private ContentBlock toImageBlock(ContentPart.Image image) {
        if (image.data() == null) {
            throw ProviderMappingException.request(providerId,
                    "Converse accepts inline image bytes only, not a URI", null);
        }
        ImageFormat format = switch (image.mediaType()) {
            case "image/png" -> ImageFormat.PNG;
            case "image/jpeg", "image/jpg" -> ImageFormat.JPEG;
            case "image/gif" -> ImageFormat.GIF;
            case "image/webp" -> ImageFormat.WEBP;
            default -> throw ProviderMappingException.request(providerId,
                    "Converse does not accept images of type " + image.mediaType(), null);
        };
        byte[] bytes;
        try {
            bytes = java.util.Base64.getDecoder().decode(image.data());
        } catch (IllegalArgumentException e) {
            throw ProviderMappingException.request(providerId, "image data was not valid base64", e);
        }
        return ContentBlock.fromImage(ImageBlock.builder()
                .format(format)
                .source(ImageSource.fromBytes(SdkBytes.fromByteArray(bytes)))
                .build());
    }

    private ConversationRole toRole(Role role) {
        return switch (role) {
            case USER, TOOL -> ConversationRole.USER;
            case ASSISTANT -> ConversationRole.ASSISTANT;
            case SYSTEM -> throw new IllegalStateException("system messages are hoisted, not mapped");
        };
    }

    private InferenceConfiguration toInferenceConfig(ProviderCall call) {
        InferenceParameters params = call.request().parameters();
        InferenceConfiguration.Builder builder = InferenceConfiguration.builder()
                .maxTokens(call.effectiveMaxOutputTokens());

        if (params.temperature() != null) {
            builder.temperature(params.temperature().floatValue());
        }
        if (params.topP() != null) {
            builder.topP(params.topP().floatValue());
        }
        if (!params.stopSequences().isEmpty()) {
            builder.stopSequences(params.stopSequences());
        }
        return builder.build();
    }

    private ToolConfiguration toToolConfiguration(InferenceRequest request) {
        if (request.tools().isEmpty()) {
            return null;
        }
        List<Tool> tools = request.tools().stream()
                .map(tool -> Tool.fromToolSpec(ToolSpecification.builder()
                        .name(tool.name())
                        .description(tool.description())
                        .inputSchema(ToolInputSchema.fromJson(toDocument(tool.parameters().toString())))
                        .build()))
                .toList();
        return ToolConfiguration.builder().tools(tools).build();
    }

    /**
     * Converts JSON text into the SDK's {@link Document} tree.
     *
     * <p>Converse models arbitrary JSON as {@code Document} rather than as a
     * string, so tool schemas and tool arguments both have to be walked across.
     */
    private Document toDocument(String json) {
        try {
            return toDocument(objectMapper.readTree(json));
        } catch (Exception e) {
            return Document.mapBuilder().build();
        }
    }

    private Document toDocument(com.fasterxml.jackson.databind.JsonNode node) {
        if (node == null || node.isNull()) {
            return Document.fromNull();
        }
        if (node.isObject()) {
            Document.MapBuilder map = Document.mapBuilder();
            node.fields().forEachRemaining(entry -> map.putDocument(entry.getKey(), toDocument(entry.getValue())));
            return map.build();
        }
        if (node.isArray()) {
            List<Document> items = new ArrayList<>();
            node.forEach(item -> items.add(toDocument(item)));
            return Document.fromList(items);
        }
        if (node.isBoolean()) {
            return Document.fromBoolean(node.asBoolean());
        }
        if (node.isIntegralNumber()) {
            return Document.fromNumber(node.asLong());
        }
        if (node.isNumber()) {
            return Document.fromNumber(node.asDouble());
        }
        return Document.fromString(node.asText());
    }
}
