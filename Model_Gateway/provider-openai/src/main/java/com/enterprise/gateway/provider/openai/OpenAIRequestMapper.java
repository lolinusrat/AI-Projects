package com.enterprise.gateway.provider.openai;

import com.enterprise.gateway.capabilities.Capability;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Builds an OpenAI chat-completions request from a neutral one.
 *
 * <p>Also used unchanged by Azure OpenAI and vLLM, which speak the same format.
 * That reuse is the reason this is a separate class from the provider: three
 * adapters sharing one mapper cannot drift apart, and a fix to tool-call
 * handling lands in all three at once.
 */
public class OpenAIRequestMapper {

    private final String providerId;

    public OpenAIRequestMapper(String providerId) {
        this.providerId = providerId;
    }

    /** Maps a call to the vendor request. */
    public OpenAIWire.ChatRequest toChatRequest(ProviderCall call, boolean stream) {
        InferenceRequest request = call.request();
        InferenceParameters params = request.parameters();

        List<OpenAIWire.Message> messages = new ArrayList<>();
        for (Message message : request.messages()) {
            messages.addAll(toWireMessages(message));
        }

        return new OpenAIWire.ChatRequest(
                call.model(),
                messages,
                call.effectiveMaxOutputTokens(),
                params.temperature(),
                params.topP(),
                params.stopSequences().isEmpty() ? null : params.stopSequences(),
                params.seed(),
                params.presencePenalty(),
                params.frequencyPenalty(),
                stream ? Boolean.TRUE : null,
                // Always requested on a stream. Without it OpenAI reports no usage
                // and the request is invisible to cost accounting.
                stream ? OpenAIWire.StreamOptions.WITH_USAGE : null,
                toTools(request.tools()),
                toToolChoice(request.toolChoice(), request.tools()),
                toResponseFormat(request.responseFormat(), call),
                call.capabilities().supports(Capability.REASONING) ? params.reasoningEffort() : null);
    }

    /**
     * Maps one neutral message onto one or more vendor messages.
     *
     * <p>One-to-many because OpenAI models tool results as separate messages with
     * role {@code tool}, one per result, while the neutral model carries them as
     * parts of a single turn. An assistant turn that made three calls therefore
     * becomes one assistant message plus three tool messages.
     */
    private List<OpenAIWire.Message> toWireMessages(Message message) {
        List<ContentPart.ToolResult> toolResults = message.content().stream()
                .filter(ContentPart.ToolResult.class::isInstance)
                .map(ContentPart.ToolResult.class::cast)
                .toList();

        if (!toolResults.isEmpty()) {
            return toolResults.stream()
                    .map(result -> new OpenAIWire.Message("tool", result.content(), null, result.toolCallId()))
                    .toList();
        }

        List<ContentPart.ToolCall> toolCalls = message.toolCalls();
        List<OpenAIWire.ToolCall> wireToolCalls = toolCalls.isEmpty() ? null
                : toolCalls.stream()
                        .map(call -> new OpenAIWire.ToolCall(null, call.id(), "function",
                                new OpenAIWire.FunctionCall(call.name(), call.argumentsJson())))
                        .toList();

        return List.of(new OpenAIWire.Message(
                toRole(message.role()), toContent(message), wireToolCalls, null));
    }

    /**
     * Renders content as a string when it is text-only, and as typed parts otherwise.
     *
     * <p>Not cosmetic. Several OpenAI-compatible servers — older vLLM builds in
     * particular — accept only the string form, so always emitting the array
     * form would break self-hosted deployments that the vendor's own API accepts.
     */
    private Object toContent(Message message) {
        boolean multimodal = message.content().stream().anyMatch(p -> p instanceof ContentPart.Image);
        if (!multimodal) {
            return message.textContent();
        }

        List<OpenAIWire.ContentPart> parts = new ArrayList<>();
        for (ContentPart part : message.content()) {
            switch (part) {
                case ContentPart.Text text -> parts.add(OpenAIWire.ContentPart.text(text.text()));
                case ContentPart.Image image -> parts.add(OpenAIWire.ContentPart.image(toImageUrl(image)));
                case ContentPart.Audio ignored -> throw ProviderMappingException.request(providerId,
                        "audio input is not supported by the chat-completions API", null);
                case ContentPart.ToolCall ignored -> { }
                case ContentPart.ToolResult ignored -> { }
            }
        }
        return parts;
    }

    /** Inline images become data URIs, which is the only inline form this API accepts. */
    private String toImageUrl(ContentPart.Image image) {
        return image.uri() != null
                ? image.uri()
                : "data:" + image.mediaType() + ";base64," + image.data();
    }

    private String toRole(Role role) {
        return switch (role) {
            case SYSTEM -> "system";
            case USER -> "user";
            case ASSISTANT -> "assistant";
            case TOOL -> "tool";
        };
    }

    private List<OpenAIWire.Tool> toTools(List<ToolDefinition> tools) {
        if (tools.isEmpty()) {
            return null;
        }
        return tools.stream()
                .map(tool -> OpenAIWire.Tool.of(tool.name(), tool.description(), tool.parameters()))
                .toList();
    }

    private Object toToolChoice(ToolChoice choice, List<ToolDefinition> tools) {
        if (tools.isEmpty()) {
            return null;
        }
        return switch (choice.mode()) {
            case AUTO -> "auto";
            case NONE -> "none";
            case REQUIRED -> "required";
            case REQUIRED_TOOL -> Map.of("type", "function",
                    "function", Map.of("name", choice.name()));
        };
    }

    /**
     * Maps the response format, degrading schema mode where the model lacks it.
     *
     * <p>Falling back from {@code json_schema} to {@code json_object} would be
     * wrong — the caller asked for an enforced schema and would receive
     * unenforced JSON while believing otherwise — so this never happens here.
     * Capability checking rejects such a request before routing reaches an
     * incapable model, which is why this method can simply trust its input.
     */
    private OpenAIWire.ResponseFormat toResponseFormat(ResponseFormat format, ProviderCall call) {
        return switch (format.kind()) {
            case TEXT -> null;
            case JSON_OBJECT -> OpenAIWire.ResponseFormat.JSON_OBJECT;
            case JSON_SCHEMA -> OpenAIWire.ResponseFormat.schema(
                    format.name() == null ? "response" : format.name(), format.schema(), format.strict());
        };
    }

    /** Maps an embedding request. */
    public OpenAIWire.EmbeddingRequest toEmbeddingRequest(String model,
                                                          List<String> inputs,
                                                          Integer dimensions) {
        return new OpenAIWire.EmbeddingRequest(model, inputs, dimensions);
    }
}
