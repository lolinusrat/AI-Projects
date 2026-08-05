package com.enterprise.gateway.common.error;

import org.springframework.lang.Nullable;

/**
 * A provider payload did not match its documented shape, in either direction.
 *
 * <p>Almost always means the vendor changed something. That makes this the most
 * operationally interesting exception in the taxonomy: a rise in
 * {@code enterprise.gateway.errors{code="provider_mapping_error"}} for one
 * provider is the earliest signal available that an adapter needs updating,
 * and it is visible here for exactly one team rather than for every application
 * in the estate.
 *
 * <p>Not retryable. The same payload will fail to map the second time.
 */
public class ProviderMappingException extends GatewayException {

    private final String providerId;
    private final String direction;

    public ProviderMappingException(String providerId, String direction, String message,
                                    @Nullable Throwable cause) {
        super(GatewayErrorCode.PROVIDER_MAPPING_ERROR,
                "could not map " + direction + " payload for provider '" + providerId + "': " + message,
                false, cause);
        this.providerId = providerId;
        this.direction = direction;
        detail("provider", providerId);
        detail("direction", direction);
    }

    public static ProviderMappingException request(String providerId, String message, @Nullable Throwable cause) {
        return new ProviderMappingException(providerId, "request", message, cause);
    }

    public static ProviderMappingException response(String providerId, String message, @Nullable Throwable cause) {
        return new ProviderMappingException(providerId, "response", message, cause);
    }

    public String providerId() {
        return providerId;
    }

    /** {@code request} when building the vendor call, {@code response} when reading its reply. */
    public String direction() {
        return direction;
    }
}
