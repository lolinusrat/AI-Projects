package com.enterprise.ai.runtime.common.exception;

import java.util.Map;

/**
 * The runtime has no usable configuration for this request.
 *
 * <p>This is the failure that says "the control plane has not published to me
 * yet", and it is why the readiness probe is separate from the liveness probe. A
 * freshly started instance with an empty configuration cache is alive but must
 * not receive traffic; reporting it ready would route requests to a service that
 * can only refuse them.
 *
 * <p>Retryable, because it resolves on its own the moment configuration arrives.
 */
public class ConfigurationException extends RuntimeServiceException {

    public ConfigurationException(String message) {
        super(ErrorType.CONFIGURATION_ERROR, message, Map.of("reasons", java.util.List.of(message)));
    }

    /** The configuration cache has never been populated. */
    public static ConfigurationException notPopulated() {
        return new ConfigurationException(
                "the runtime configuration cache has not been populated from the control plane");
    }

    @Override
    public boolean retryable() {
        return true;
    }
}
