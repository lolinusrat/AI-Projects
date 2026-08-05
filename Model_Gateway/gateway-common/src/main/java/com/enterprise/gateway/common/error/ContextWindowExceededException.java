package com.enterprise.gateway.common.error;

/**
 * The prompt does not fit the model's context window.
 *
 * <p>Checked by the gateway before dispatch, using its own estimate, so the
 * caller gets a clear answer instead of a vendor 400 that arrives after the
 * whole payload has been uploaded — which for a long-document request can be
 * seconds and megabytes wasted.
 *
 * <p>The estimate is deliberately conservative. Under-estimating produces the
 * vendor error this check exists to prevent; over-estimating rejects a request
 * that would have fit. The first failure mode is worse, so the check reserves
 * room for the requested output tokens as well as the prompt.
 */
public class ContextWindowExceededException extends GatewayException {

    private final String model;
    private final long estimatedTokens;
    private final long contextWindow;

    public ContextWindowExceededException(String model, long estimatedTokens, long contextWindow) {
        super(GatewayErrorCode.CONTEXT_WINDOW_EXCEEDED,
                "request needs about " + estimatedTokens + " tokens but '" + model
                        + "' has a context window of " + contextWindow,
                false);
        this.model = model;
        this.estimatedTokens = estimatedTokens;
        this.contextWindow = contextWindow;
        detail("model", model);
        detail("estimatedTokens", estimatedTokens);
        detail("contextWindow", contextWindow);
    }

    public String model() {
        return model;
    }

    /** The gateway's estimate, including reserved output tokens. */
    public long estimatedTokens() {
        return estimatedTokens;
    }

    public long contextWindow() {
        return contextWindow;
    }
}
