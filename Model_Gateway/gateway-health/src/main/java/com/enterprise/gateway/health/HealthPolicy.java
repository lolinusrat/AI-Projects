package com.enterprise.gateway.health;

import com.enterprise.gateway.common.error.AuthenticationException;
import com.enterprise.gateway.common.error.CapabilityNotSupportedException;
import com.enterprise.gateway.common.error.ContextWindowExceededException;
import com.enterprise.gateway.common.error.GatewayException;
import com.enterprise.gateway.common.error.InvalidRequestException;
import com.enterprise.gateway.common.error.ModelNotFoundException;
import com.enterprise.gateway.common.error.ProviderRateLimitedException;
import com.enterprise.gateway.common.error.QuotaExceededException;

/**
 * Decides which failures are evidence that a provider is unwell.
 *
 * <p>The most consequential judgement in the health layer, and the one that is
 * usually got wrong by counting every non-2xx response. Two categories must not
 * open a circuit:
 *
 * <ul>
 *   <li><strong>The caller's fault.</strong> A prompt that exceeds the context
 *       window, a request needing a capability the model lacks, a malformed
 *       payload — the provider is working perfectly and is telling us so. One
 *       application looping on a bad request would otherwise take a healthy
 *       provider offline for every other application in the estate.
 *   <li><strong>Rate limiting.</strong> A 429 means the provider is <em>up</em>
 *       and busy. Opening a breaker on it removes capacity from a provider that
 *       was working, at exactly the moment demand is highest, and turns a
 *       throttling event into an outage. Saturation is a routing input, handled
 *       by the limiter and by failover — not a health signal.
 * </ul>
 *
 * <p>What does count is anything suggesting the provider cannot serve a
 * well-formed request: timeouts, 5xx, transport failures, rejected credentials,
 * and payloads that no longer map — the last of these usually meaning the
 * vendor changed something and the adapter has not caught up.
 */
public final class HealthPolicy {

    private HealthPolicy() {
    }

    /** Whether a failure should count against a deployment's health and its circuit breaker. */
    public static boolean countsAgainstHealth(Throwable failure) {
        if (failure instanceof ProviderRateLimitedException || failure instanceof QuotaExceededException) {
            return false;
        }
        if (failure instanceof CapabilityNotSupportedException
                || failure instanceof ContextWindowExceededException
                || failure instanceof InvalidRequestException
                || failure instanceof ModelNotFoundException) {
            return false;
        }
        // A rejected credential is the provider being unusable to us, which is what
        // health measures. It also, correctly, opens the breaker fast: hammering a
        // provider with a dead key produces nothing but audit noise on their side.
        if (failure instanceof AuthenticationException) {
            return true;
        }
        if (failure instanceof GatewayException gatewayException) {
            return gatewayException.retryable() || isServerSide(gatewayException);
        }
        // An unrecognised throwable escaping an adapter is itself a defect, and the
        // safe reading is that the deployment is not behaving.
        return true;
    }

    private static boolean isServerSide(GatewayException exception) {
        return exception.errorCode().httpStatus() >= 500;
    }
}
