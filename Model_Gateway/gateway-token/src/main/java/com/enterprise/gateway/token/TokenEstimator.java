package com.enterprise.gateway.token;

import com.enterprise.gateway.common.model.ContentPart;
import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.common.model.Message;
import com.enterprise.gateway.common.model.ToolDefinition;

/**
 * Approximates a request's token count before it is sent.
 *
 * <p>Used for two things only: rejecting a prompt that cannot fit a context
 * window, and charging the token-per-minute budget before a call the gateway
 * has not yet made. Both are admission decisions, and both tolerate an
 * approximation — neither is ever reported as usage. Actual accounting always
 * comes from the provider.
 *
 * <p>The gateway deliberately does not carry a real tokeniser. Doing so would
 * mean shipping one per vendor family, keeping each in step with model
 * releases, and spending real CPU on the request path to compute a number used
 * only to decide whether to proceed. The heuristic below is within a few per
 * cent for English prose, and the interesting failure mode — an under-estimate
 * that lets an over-long prompt through — is handled by
 * {@link #SAFETY_MARGIN} and, ultimately, by the provider's own error.
 *
 * <p>Estimates are biased <em>high</em> throughout. An over-estimate rejects a
 * request that might have fit, which the caller sees immediately and can act
 * on; an under-estimate produces a vendor error after the whole payload has
 * been uploaded, which looks like an outage.
 */
public class TokenEstimator {

    /** Characters per token for typical English prose. */
    public static final double CHARS_PER_TOKEN = 3.6;

    /** Per-message overhead for role markers and framing, in tokens. */
    public static final int MESSAGE_OVERHEAD = 4;

    /**
     * Flat estimate per image.
     *
     * <p>Genuinely rough: real image cost depends on resolution, which the
     * gateway does not decode a payload to discover. Sized near the upper end of
     * what a full-page screenshot costs, so vision requests are rejected early
     * rather than late.
     */
    public static final int TOKENS_PER_IMAGE = 1_200;

    /** Fraction added to every estimate to absorb tokeniser differences between vendors. */
    public static final double SAFETY_MARGIN = 0.10;

    /** Estimates the prompt tokens a request will consume, tools and attachments included. */
    public long estimatePromptTokens(InferenceRequest request) {
        long tokens = 0;
        for (Message message : request.messages()) {
            tokens += MESSAGE_OVERHEAD;
            for (ContentPart part : message.content()) {
                tokens += estimatePart(part);
            }
        }
        for (ToolDefinition tool : request.tools()) {
            // Tool schemas are serialised into the prompt by every provider, and a
            // large schema set is easily thousands of tokens. Omitting them is the
            // most common way a context-window check is wrong.
            tokens += estimateText(tool.name())
                    + estimateText(tool.description())
                    + estimateText(tool.parameters().toString());
        }
        return withMargin(tokens);
    }

    /**
     * Total tokens the request will occupy in the context window, output included.
     *
     * <p>Reserving output space is what the check is actually about: a prompt
     * that fits in a window with no room left to answer produces a truncated
     * response, not an error, and truncated responses are much harder to
     * diagnose than rejections.
     */
    public long estimateContextTokens(InferenceRequest request, int maxOutputTokens) {
        return estimatePromptTokens(request) + maxOutputTokens;
    }

    private long estimatePart(ContentPart part) {
        return switch (part) {
            case ContentPart.Text text -> estimateText(text.text());
            case ContentPart.Image ignored -> TOKENS_PER_IMAGE;
            // Audio is billed per second by every provider that accepts it, on a
            // scale unrelated to text tokens. A flat figure here is a placeholder
            // that keeps the estimate non-zero rather than a meaningful count.
            case ContentPart.Audio ignored -> TOKENS_PER_IMAGE;
            case ContentPart.ToolCall call -> estimateText(call.name()) + estimateText(call.argumentsJson());
            case ContentPart.ToolResult result -> estimateText(result.content());
        };
    }

    /** Estimates tokens for a plain string. */
    public long estimateText(String text) {
        if (text == null || text.isEmpty()) {
            return 0;
        }
        return (long) Math.ceil(text.length() / CHARS_PER_TOKEN);
    }

    private long withMargin(long tokens) {
        return (long) Math.ceil(tokens * (1 + SAFETY_MARGIN));
    }
}
