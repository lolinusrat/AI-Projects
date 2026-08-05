package com.enterprise.gateway.common.error;

import org.springframework.lang.Nullable;

/**
 * The gateway's credential for a provider was rejected.
 *
 * <p>This is an operator problem, not a caller problem: a key was rotated
 * without the gateway being updated, an IAM role lost a permission, or an OAuth
 * client was disabled. It surfaces as 502 rather than 401 precisely so the
 * caller does not mistake it for its own credential failing and retry into the
 * same wall — see {@link GatewayErrorCode#AUTHENTICATION_FAILED}.
 *
 * <p>Never retryable and never a reason to fail over silently: if the primary
 * provider's credential is dead, that fact must reach an operator rather than
 * being absorbed by shifting all traffic to the secondary and quietly doubling
 * its bill.
 */
public class AuthenticationException extends GatewayException {

    private final String providerId;

    public AuthenticationException(String providerId, String message) {
        this(providerId, message, null);
    }

    public AuthenticationException(String providerId, String message, @Nullable Throwable cause) {
        super(GatewayErrorCode.AUTHENTICATION_FAILED,
                "credential for provider '" + providerId + "' was rejected: " + message,
                false, cause);
        this.providerId = providerId;
        detail("provider", providerId);
    }

    public String providerId() {
        return providerId;
    }
}
