package com.enterprise.gateway.capabilities;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprise.gateway.common.error.CapabilityNotSupportedException;
import com.enterprise.gateway.common.error.InvalidRequestException;
import com.enterprise.gateway.common.model.ContentPart;
import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.common.model.Message;
import com.enterprise.gateway.common.model.RequestAttribution;
import com.enterprise.gateway.common.model.ResponseFormat;
import com.enterprise.gateway.common.model.Role;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CapabilityResolverTest {

    private final CapabilityResolver resolver = new CapabilityResolver();
    private final ObjectMapper mapper = new ObjectMapper();

    private InferenceRequest.Builder request() {
        return InferenceRequest.builder()
                .modelProfile("enterprise-chat")
                .attribution(RequestAttribution.ofApplication("test-app"))
                .message(Message.user("hello"));
    }

    @Test
    @DisplayName("a plain text request needs only chat")
    void plainTextNeedsOnlyChat() {
        assertThat(resolver.requiredFor(request().build())).containsExactly(Capability.CHAT);
    }

    @Test
    @DisplayName("an image in the prompt requires vision")
    void imageRequiresVision() {
        InferenceRequest withImage = request()
                .messages(List.of(new Message(Role.USER,
                        List.of(new ContentPart.Text("what is this?"),
                                ContentPart.Image.inline("image/png", "aGVsbG8=")))))
                .build();

        assertThat(resolver.requiredFor(withImage)).contains(Capability.VISION);
    }

    @Test
    @DisplayName("a vision request is rejected before a text-only model is ever called")
    void rejectsVisionOnTextOnlyModel() {
        InferenceRequest withImage = request()
                .messages(List.of(new Message(Role.USER,
                        List.of(ContentPart.Image.inline("image/png", "aGVsbG8=")))))
                .build();

        ModelCapabilities textOnly = ModelCapabilities.builder()
                .supports(Capability.CHAT, Capability.STREAMING)
                .contextWindow(8192).maxOutputTokens(4096)
                .build();

        // The failure this prevents is not a vendor error. Several providers accept
        // the request, ignore the image and answer from the surrounding text — a
        // confident, plausible, wrong answer with a 200 status.
        assertThatThrownBy(() -> resolver.validate(withImage, "text-model", textOnly))
                .isInstanceOf(CapabilityNotSupportedException.class)
                .hasMessageContaining("vision");
    }

    @Test
    @DisplayName("json schema and json mode are distinct requirements")
    void schemaModeIsNotJsonMode() {
        InferenceRequest schemaRequest = request()
                .responseFormat(ResponseFormat.jsonSchema("out", mapper.createObjectNode()))
                .build();
        InferenceRequest objectRequest = request()
                .responseFormat(ResponseFormat.JSON_OBJECT)
                .build();

        assertThat(resolver.requiredFor(schemaRequest)).contains(Capability.JSON_SCHEMA);
        assertThat(resolver.requiredFor(objectRequest)).contains(Capability.JSON_MODE);

        ModelCapabilities jsonModeOnly = ModelCapabilities.builder()
                .supports(Capability.CHAT, Capability.JSON_MODE)
                .contextWindow(8192).maxOutputTokens(4096)
                .build();

        // A model that only has json mode must not silently serve a schema request:
        // the caller believes decoding is constrained and it is not.
        assertThat(resolver.canServe(schemaRequest, jsonModeOnly)).isFalse();
        assertThat(resolver.canServe(objectRequest, jsonModeOnly)).isTrue();
    }

    @Test
    @DisplayName("forcing a tool choice requires tool calling even with tools declared")
    void requiredToolChoiceNeedsToolCalling() {
        InferenceRequest forced = request()
                .tools(List.of(new com.enterprise.gateway.common.model.ToolDefinition(
                        "lookup", "look something up", mapper.createObjectNode())))
                .toolChoice(com.enterprise.gateway.common.model.ToolChoice.REQUIRED)
                .build();

        assertThat(resolver.requiredFor(forced)).contains(Capability.TOOL_CALLING);
    }

    @Test
    @DisplayName("a seed is a preference, not a hard requirement")
    void seedDoesNotBlockRouting() {
        InferenceRequest seeded = request()
                .parameters(com.enterprise.gateway.common.model.InferenceParameters.builder()
                        .seed(42L).build())
                .build();

        // A model ignoring a seed produces a different valid answer. Treating it as
        // a hard requirement would reject perfectly good routes for no benefit.
        assertThat(resolver.requiredFor(seeded)).doesNotContain(Capability.SEED);
    }

    @Test
    @DisplayName("rejects an image larger than the model accepts")
    void rejectsOversizedImage() {
        String base64 = "A".repeat(4000);
        InferenceRequest large = request()
                .messages(List.of(new Message(Role.USER,
                        List.of(ContentPart.Image.inline("image/png", base64)))))
                .build();

        ModelCapabilities smallImages = ModelCapabilities.builder()
                .supports(Capability.CHAT, Capability.VISION)
                .contextWindow(8192).maxOutputTokens(4096)
                .maxImageBytes(1000)
                .build();

        assertThatThrownBy(() -> resolver.validate(large, "vision-model", smallImages))
                .isInstanceOf(InvalidRequestException.class)
                .hasMessageContaining("exceeds");
    }

    @Test
    @DisplayName("rejects an image media type the model does not accept")
    void rejectsUnsupportedMediaType() {
        InferenceRequest tiff = request()
                .messages(List.of(new Message(Role.USER,
                        List.of(ContentPart.Image.inline("image/tiff", "aGVsbG8=")))))
                .build();

        ModelCapabilities pngOnly = ModelCapabilities.builder()
                .supports(Capability.CHAT, Capability.VISION)
                .contextWindow(8192).maxOutputTokens(4096)
                .supportedImageTypes(List.of("image/png"))
                .build();

        assertThatThrownBy(() -> resolver.validate(tiff, "vision-model", pngOnly))
                .isInstanceOf(CapabilityNotSupportedException.class);
    }

    @Test
    @DisplayName("provider support narrows what a model claims")
    void adapterSupportNarrowsModelClaims() {
        ModelCapabilities modelClaims = ModelCapabilities.builder()
                .supports(Capability.CHAT, Capability.VISION, Capability.TOOL_CALLING)
                .contextWindow(100000).maxOutputTokens(4096)
                .build();

        ProviderCapabilities adapterHas = new ProviderCapabilities("test",
                java.util.EnumSet.of(Capability.CHAT, Capability.TOOL_CALLING), "test-wire");

        ModelCapabilities usable = adapterHas.intersect(modelClaims);

        // The vendor may well offer vision on this model; this adapter has not
        // mapped it, and an honest declaration produces a clean rejection instead
        // of a mapping failure at dispatch.
        assertThat(usable.supports(Capability.VISION)).isFalse();
        assertThat(usable.supports(Capability.TOOL_CALLING)).isTrue();
        assertThat(usable.contextWindow()).isEqualTo(100000);
    }
}
