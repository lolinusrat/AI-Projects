package com.enterprise.gateway.capabilities;

import com.enterprise.gateway.common.error.CapabilityNotSupportedException;
import com.enterprise.gateway.common.error.InvalidRequestException;
import com.enterprise.gateway.common.model.ContentPart;
import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.common.model.Message;
import com.enterprise.gateway.common.model.ResponseFormat;
import com.enterprise.gateway.common.model.Role;
import com.enterprise.gateway.common.model.ToolChoice;
import java.util.EnumSet;
import java.util.Set;

/**
 * Works out what a request needs, and whether a model can provide it.
 *
 * <p>Runs before dispatch. Rejecting here rather than at the provider is worth
 * a paragraph, because the failure modes it prevents are not symmetric.
 * Sending a vision prompt to a text-only model does not reliably produce an
 * error — several providers accept the request, ignore the image and answer
 * from the surrounding text. The caller then receives a confident, plausible,
 * wrong answer with a 200 status. No amount of downstream retrying finds that
 * bug. Checking capabilities up front makes it structurally impossible.
 *
 * <p>Stateless and safe to share.
 */
public class CapabilityResolver {

    /**
     * Derives the capabilities a request cannot be served without.
     *
     * <p>Only <em>hard</em> requirements are returned. A stop sequence is a hard
     * requirement because a model that ignores it will overrun; a seed is not,
     * because a model that ignores it merely produces a different valid answer.
     * Treating soft preferences as requirements would reject perfectly good
     * routes for no benefit.
     */
    public Set<Capability> requiredFor(InferenceRequest request) {
        EnumSet<Capability> required = EnumSet.of(Capability.CHAT);

        if (request.stream()) {
            required.add(Capability.STREAMING);
        }
        if (request.hasTools()) {
            required.add(Capability.TOOL_CALLING);
        }
        if (request.toolChoice().mode() == ToolChoice.Mode.REQUIRED
                || request.toolChoice().mode() == ToolChoice.Mode.REQUIRED_TOOL) {
            // Forcing a call is a stronger demand than offering tools: a model that
            // merely tolerates tool definitions cannot be made to commit to one.
            required.add(Capability.TOOL_CALLING);
        }

        switch (request.responseFormat().kind()) {
            case JSON_OBJECT -> required.add(Capability.JSON_MODE);
            case JSON_SCHEMA -> required.add(Capability.JSON_SCHEMA);
            case TEXT -> { }
        }

        for (Message message : request.messages()) {
            if (message.role() == Role.SYSTEM) {
                required.add(Capability.SYSTEM_PROMPT);
            }
            for (ContentPart part : message.content()) {
                if (part instanceof ContentPart.Image) {
                    required.add(Capability.VISION);
                } else if (part instanceof ContentPart.Audio) {
                    required.add(Capability.AUDIO_INPUT);
                }
            }
        }

        if (!request.parameters().stopSequences().isEmpty()) {
            required.add(Capability.STOP_SEQUENCES);
        }
        if (request.parameters().reasoningEffort() != null) {
            required.add(Capability.REASONING);
        }

        return required;
    }

    /**
     * Validates a request against a model, throwing if anything is missing.
     *
     * @param model        provider-native model name, for the error message
     * @param capabilities what that model can do, already intersected with the adapter's support
     * @throws CapabilityNotSupportedException if the model cannot serve the request
     */
    public void validate(InferenceRequest request, String model, ModelCapabilities capabilities) {
        Set<Capability> missing = capabilities.missing(requiredFor(request));
        if (!missing.isEmpty()) {
            throw new CapabilityNotSupportedException(model, missing.stream().map(Capability::wireName).toList());
        }
        validateAttachments(request, model, capabilities);
    }

    /** Whether a model could serve this request at all, without throwing. Used by the router to filter routes. */
    public boolean canServe(InferenceRequest request, ModelCapabilities capabilities) {
        return capabilities.supportsAll(requiredFor(request));
    }

    /**
     * Enforces the model's per-image limits.
     *
     * <p>Separate from the capability check because "supports vision" and
     * "accepts this particular image" are different questions, and the second
     * one has limits that vary by model even within a provider.
     */
    private void validateAttachments(InferenceRequest request, String model, ModelCapabilities capabilities) {
        int images = 0;
        for (Message message : request.messages()) {
            for (ContentPart part : message.content()) {
                if (!(part instanceof ContentPart.Image image)) {
                    continue;
                }
                images++;
                if (!capabilities.supportedImageTypes().isEmpty()
                        && !capabilities.supportedImageTypes().contains(image.mediaType())) {
                    throw new CapabilityNotSupportedException(model,
                            java.util.List.of("image media type " + image.mediaType()));
                }
                if (image.data() != null && capabilities.maxImageBytes() > 0) {
                    // Base64 inflates by 4/3; the limit is on the decoded size the provider sees.
                    long decodedBytes = (long) (image.data().length() * 3L / 4L);
                    if (decodedBytes > capabilities.maxImageBytes()) {
                        throw new InvalidRequestException(
                                "image of about " + decodedBytes + " bytes exceeds the "
                                        + capabilities.maxImageBytes() + " byte limit for model '" + model + "'");
                    }
                }
            }
        }
        if (images > 0 && capabilities.maxImages() > 0 && images > capabilities.maxImages()) {
            throw new InvalidRequestException(
                    "request carries " + images + " images but model '" + model
                            + "' accepts at most " + capabilities.maxImages());
        }
    }

    /** Convenience for the {@code /internal/embeddings} path, whose requirement is fixed. */
    public void validateEmbeddings(String model, ModelCapabilities capabilities) {
        if (!capabilities.supports(Capability.EMBEDDINGS)) {
            throw new CapabilityNotSupportedException(model, java.util.List.of(Capability.EMBEDDINGS.wireName()));
        }
    }

    /** Whether a response format asks for something stronger than free text. */
    public static boolean isStructured(ResponseFormat format) {
        return format.kind() != ResponseFormat.Kind.TEXT;
    }
}
