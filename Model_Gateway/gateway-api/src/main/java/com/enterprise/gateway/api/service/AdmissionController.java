package com.enterprise.gateway.api.service;

import com.enterprise.gateway.api.config.GatewayProperties;
import com.enterprise.gateway.capabilities.CapabilityResolver;
import com.enterprise.gateway.common.error.ContextWindowExceededException;
import com.enterprise.gateway.common.error.InvalidRequestException;
import com.enterprise.gateway.common.model.ContentPart;
import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.common.model.Message;
import com.enterprise.gateway.common.model.ToolChoice;
import com.enterprise.gateway.common.model.ToolDefinition;
import com.enterprise.gateway.routing.ResolvedTarget;
import com.enterprise.gateway.token.TokenEstimator;
import java.util.HashSet;
import java.util.Set;

/**
 * Rejects what cannot succeed, before any provider is called.
 *
 * <p>Two passes, because the two kinds of invalidity are known at different
 * points:
 *
 * <ul>
 *   <li>{@link #validate} runs once, before routing, on the things that are
 *       wrong regardless of which model would serve the request — an oversized
 *       attachment, a tool choice naming an undeclared tool.
 *   <li>{@link #validateAgainstTarget} runs per candidate, after routing has
 *       picked one, on the things that depend on the model — capabilities and
 *       the context window.
 * </ul>
 *
 * <p>Running the second pass per candidate rather than once is what makes
 * failover across models with different context windows work: a prompt that
 * does not fit the first candidate may fit the second, and the check has to be
 * asked of each.
 *
 * <p>The value of failing here rather than at the provider is not merely a
 * faster error. Several providers accept a request they cannot honour — a
 * vision prompt to a text-only model comes back as a confident answer generated
 * from the surrounding text, with a 200 status. Admission control makes that
 * outcome structurally impossible.
 */
public class AdmissionController {

    private final CapabilityResolver capabilityResolver;
    private final TokenEstimator tokenEstimator;
    private final GatewayProperties properties;

    public AdmissionController(CapabilityResolver capabilityResolver,
                               TokenEstimator tokenEstimator,
                               GatewayProperties properties) {
        this.capabilityResolver = capabilityResolver;
        this.tokenEstimator = tokenEstimator;
        this.properties = properties;
    }

    /** Model-independent validation, run once before routing. */
    public void validate(InferenceRequest request) {
        GatewayProperties.Limits limits = properties.limits();

        if (request.messages().size() > limits.maxMessages()) {
            throw new InvalidRequestException("messages",
                    "request carries " + request.messages().size() + " messages; the gateway accepts at most "
                            + limits.maxMessages());
        }
        if (request.tools().size() > limits.maxTools()) {
            throw new InvalidRequestException("tools",
                    "request declares " + request.tools().size() + " tools; the gateway accepts at most "
                            + limits.maxTools());
        }

        validateToolConsistency(request);
        validateAttachments(request, limits);
    }

    /**
     * Checks that tool references resolve.
     *
     * <p>A {@code REQUIRED_TOOL} naming a tool that was never declared is
     * accepted by some providers, which then quietly fall back to free choice.
     * The caller believes it forced a specific tool and did not.
     */
    private void validateToolConsistency(InferenceRequest request) {
        if (request.toolChoice().mode() != ToolChoice.Mode.REQUIRED_TOOL) {
            return;
        }
        Set<String> declared = new HashSet<>();
        for (ToolDefinition tool : request.tools()) {
            declared.add(tool.name());
        }
        if (!declared.contains(request.toolChoice().name())) {
            throw new InvalidRequestException("toolChoice.name",
                    "toolChoice requires '" + request.toolChoice().name()
                            + "' but that tool is not declared; declared tools are " + declared);
        }
    }

    /**
     * Enforces the gateway's own attachment ceilings.
     *
     * <p>Independent of any model's limits, and lower-level: this is about not
     * letting one request occupy hundreds of megabytes of gateway heap while it
     * is being re-encoded for a provider. Model-specific image limits are
     * checked separately, by the capability resolver.
     */
    private void validateAttachments(InferenceRequest request, GatewayProperties.Limits limits) {
        long totalBytes = 0;
        int attachments = 0;

        for (Message message : request.messages()) {
            for (ContentPart part : message.content()) {
                String data = switch (part) {
                    case ContentPart.Image image -> image.data();
                    case ContentPart.Audio audio -> audio.data();
                    default -> null;
                };
                if (data == null) {
                    continue;
                }
                attachments++;
                // Base64 inflates by 4/3; the limit is on the decoded size.
                totalBytes += data.length() * 3L / 4L;
            }
        }

        if (attachments > limits.maxAttachments()) {
            throw new InvalidRequestException("attachments",
                    "request carries " + attachments + " attachments; the gateway accepts at most "
                            + limits.maxAttachments());
        }
        if (totalBytes > limits.maxAttachmentBytes()) {
            throw new InvalidRequestException("attachments",
                    "attachments total about " + totalBytes + " bytes; the gateway accepts at most "
                            + limits.maxAttachmentBytes());
        }
    }

    /**
     * Model-dependent validation, run per candidate.
     *
     * @throws com.enterprise.gateway.common.error.CapabilityNotSupportedException if the model cannot serve it
     * @throws ContextWindowExceededException if the prompt plus reserved output does not fit
     */
    public void validateAgainstTarget(InferenceRequest request, ResolvedTarget target) {
        capabilityResolver.validate(request, target.model(), target.capabilities());
        validateContextWindow(request, target);
    }

    /**
     * Checks the prompt fits, with room to answer.
     *
     * <p>The reserved output allowance is the part that matters. A prompt that
     * fits a window with nothing left over does not fail — it produces a
     * truncated answer, which looks like a model quality problem and is
     * substantially harder to diagnose than a rejection naming the actual limit.
     */
    private void validateContextWindow(InferenceRequest request, ResolvedTarget target) {
        int reservedOutput = Math.min(
                request.parameters().maxOutputTokens() == null
                        ? target.capabilities().maxOutputTokens()
                        : request.parameters().maxOutputTokens(),
                target.capabilities().maxOutputTokens());

        long needed = tokenEstimator.estimateContextTokens(request, reservedOutput);
        long window = target.capabilities().contextWindow();

        if (needed > window) {
            throw new ContextWindowExceededException(target.model(), needed, window);
        }
    }

    /** The token reservation to charge the limiter before a call is made. */
    public long tokenReservation(InferenceRequest request, ResolvedTarget target) {
        int reservedOutput = Math.min(
                request.parameters().maxOutputTokens() == null
                        ? target.capabilities().maxOutputTokens()
                        : request.parameters().maxOutputTokens(),
                target.capabilities().maxOutputTokens());
        return tokenEstimator.estimateContextTokens(request, reservedOutput);
    }
}
