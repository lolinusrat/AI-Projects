package com.enterprise.gateway.common.error;

import java.time.Duration;
import org.springframework.lang.Nullable;

/**
 * A provider did not respond within the deployment's configured timeout.
 *
 * <p>Retryable, with one caveat that matters for cost: a timeout does not mean
 * the provider did no work. A request that timed out at 30 seconds may well
 * have been generating the whole time and will be billed. Failing over
 * therefore pays twice for one answer, which is the right trade for an
 * interactive request and the wrong one for a large batch job — so the timeout
 * is per-deployment configuration rather than a single global value.
 */
public class ProviderTimeoutException extends GatewayException {

    private final String providerId;
    private final Duration timeout;

    public ProviderTimeoutException(String providerId, Duration timeout, @Nullable Throwable cause) {
        super(GatewayErrorCode.PROVIDER_TIMEOUT,
                "provider '" + providerId + "' did not respond within " + timeout.toMillis() + "ms",
                true, cause);
        this.providerId = providerId;
        this.timeout = timeout;
        detail("provider", providerId);
        detail("timeoutMillis", timeout.toMillis());
    }

    public String providerId() {
        return providerId;
    }

    public Duration timeout() {
        return timeout;
    }
}
