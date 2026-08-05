package com.enterprise.gateway.common.error;

import java.time.Duration;
import org.springframework.lang.Nullable;

/**
 * A rate limit was hit — either the vendor's, or the gateway's own budget for that vendor.
 *
 * <p>{@code scope} distinguishes the two, and the distinction changes what an
 * operator should do. A {@code provider} scope means the vendor pushed back and
 * the account needs more quota; a {@code gateway} scope means the gateway's
 * configured RPM or TPM for that deployment is set below what the vendor would
 * actually allow, and the fix is a configuration change.
 *
 * <p>Retryable, but only after {@link #retryAfter()}. Failover to a different
 * provider is usually the better response and the router attempts it first.
 */
public class ProviderRateLimitedException extends GatewayException {

    private final String scope;
    private final Duration retryAfter;

    public ProviderRateLimitedException(String scope, String message, @Nullable Duration retryAfter) {
        super(GatewayErrorCode.PROVIDER_RATE_LIMITED, message, true);
        this.scope = scope;
        this.retryAfter = retryAfter == null ? Duration.ofSeconds(1) : retryAfter;
        detail("scope", scope);
        detail("retryAfterSeconds", this.retryAfter.toSeconds());
    }

    /** Which limiter rejected the request: {@code provider} or {@code gateway}. */
    public String scope() {
        return scope;
    }

    @Override
    public Duration retryAfter() {
        return retryAfter;
    }
}
