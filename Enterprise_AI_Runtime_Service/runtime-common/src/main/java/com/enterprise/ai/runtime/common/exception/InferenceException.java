package com.enterprise.ai.runtime.common.exception;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Inference failed at the Model Gateway or beyond it.
 *
 * <p>The retryable verdict is passed through from the gateway rather than
 * inferred here. The gateway knows whether it already failed over, whether the
 * provider is rate-limiting or genuinely down, and whether another attempt would
 * hit the same unhealthy upstream. Re-deriving that from a status code in this
 * service would second-guess the component with the information.
 */
public class InferenceException extends RuntimeServiceException {

    private final boolean retryable;

    public InferenceException(String provider, Integer providerStatus, boolean retryable,
                              String message, Throwable cause) {
        super(ErrorType.PROVIDER_ERROR, message, details(provider, providerStatus, retryable), cause);
        this.retryable = retryable;
    }

    /** The gateway could not be reached at all, which is always worth another attempt. */
    public static InferenceException gatewayUnreachable(String message, Throwable cause) {
        return new InferenceException("model-gateway", null, true,
                "could not reach the model gateway: " + message, cause);
    }

    /**
     * The gateway answered with something this service cannot parse.
     *
     * <p>Not retryable: a malformed response from our own platform is deploy
     * skew, and the next attempt will fail to parse in exactly the same way.
     */
    public static InferenceException malformedResponse(String message) {
        return new InferenceException("model-gateway", null, false,
                "could not parse the model gateway response: " + message, null);
    }

    @Override
    public boolean retryable() {
        return retryable;
    }

    private static Map<String, Object> details(String provider, Integer providerStatus, boolean retryable) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("provider", provider == null ? "unknown" : provider);
        if (providerStatus != null) {
            details.put("providerStatus", providerStatus);
        }
        details.put("retryable", retryable);
        return details;
    }
}
