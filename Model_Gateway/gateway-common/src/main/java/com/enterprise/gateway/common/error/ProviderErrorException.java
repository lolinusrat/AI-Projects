package com.enterprise.gateway.common.error;

import org.springframework.lang.Nullable;

/**
 * A provider returned an error the adapter could not resolve into anything more specific.
 *
 * <p>The fallback of the taxonomy. {@code providerStatus} is carried for
 * support escalations — a vendor asks for its own status code and request id,
 * not for the gateway's — but callers should branch on
 * {@link #retryable()} rather than on that status, since what a given vendor
 * means by 500 is exactly the knowledge this component exists to absorb.
 */
public class ProviderErrorException extends GatewayException {

    private final String providerId;
    private final Integer providerStatus;
    private final String providerRequestId;

    public ProviderErrorException(String providerId, @Nullable Integer providerStatus,
                                  String message, boolean retryable) {
        this(providerId, providerStatus, null, message, retryable, null);
    }

    public ProviderErrorException(String providerId, @Nullable Integer providerStatus,
                                  @Nullable String providerRequestId, String message,
                                  boolean retryable, @Nullable Throwable cause) {
        super(GatewayErrorCode.PROVIDER_ERROR,
                "provider '" + providerId + "' returned an error: " + message, retryable, cause);
        this.providerId = providerId;
        this.providerStatus = providerStatus;
        this.providerRequestId = providerRequestId;
        detail("provider", providerId);
        detail("providerStatus", providerStatus);
        detail("providerRequestId", providerRequestId);
        detail("retryable", retryable);
    }

    public String providerId() {
        return providerId;
    }

    /** The vendor's own HTTP status, when there was one. */
    @Nullable
    public Integer providerStatus() {
        return providerStatus;
    }

    /** The vendor's request id, the thing their support will ask for. */
    @Nullable
    public String providerRequestId() {
        return providerRequestId;
    }
}
