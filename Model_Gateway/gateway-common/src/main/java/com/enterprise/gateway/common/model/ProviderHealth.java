package com.enterprise.gateway.common.model;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * The gateway's current view of one provider deployment.
 *
 * <p>Health here is derived from live request outcomes, not from polling a
 * vendor status page. A vendor that reports itself green while returning 529s
 * to this account is offline as far as routing is concerned, and routing acts
 * on this record.
 *
 * @param providerId          the provider
 * @param deploymentId        the deployment, since one provider can have several with different health
 * @param state               the routable verdict
 * @param successRate         fraction of recent calls that succeeded, 0.0–1.0
 * @param averageLatency      mean latency over the recent window
 * @param consecutiveFailures failures since the last success, which is what drives the breaker
 * @param circuitState        the breaker's own state, reported for operators
 * @param observedAt          when this snapshot was taken
 * @param detail              short human-readable reason, safe to log
 */
public record ProviderHealth(
        String providerId,
        String deploymentId,
        State state,
        double successRate,
        Duration averageLatency,
        int consecutiveFailures,
        CircuitState circuitState,
        Instant observedAt,
        @Nullable String detail) {

    public ProviderHealth {
        Objects.requireNonNull(providerId, "providerId must not be null");
        Objects.requireNonNull(state, "state must not be null");
        circuitState = circuitState == null ? CircuitState.CLOSED : circuitState;
        averageLatency = averageLatency == null ? Duration.ZERO : averageLatency;
        observedAt = observedAt == null ? Instant.now() : observedAt;
    }

    /** The optimistic starting state for a deployment that has served no traffic yet. */
    public static ProviderHealth unknown(String providerId, String deploymentId) {
        return new ProviderHealth(providerId, deploymentId, State.HEALTHY, 1.0, Duration.ZERO,
                0, CircuitState.CLOSED, Instant.now(), "no observations yet");
    }

    public static ProviderHealth offline(String providerId, String deploymentId, String detail) {
        return new ProviderHealth(providerId, deploymentId, State.OFFLINE, 0.0, Duration.ZERO,
                0, CircuitState.OPEN, Instant.now(), detail);
    }

    /** Whether the router may send traffic here. Degraded deployments still take traffic — at lower preference. */
    public boolean routable() {
        return state != State.OFFLINE;
    }

    /** The routable verdict for a deployment. */
    public enum State {

        /** Serving normally. */
        HEALTHY,

        /** Serving, but with elevated errors or latency. Used only if nothing healthy is available. */
        DEGRADED,

        /** Not to be called. The breaker is open or the deployment is administratively disabled. */
        OFFLINE
    }

    /** Resilience4j breaker states, mirrored so consumers need no Resilience4j dependency. */
    public enum CircuitState {
        CLOSED,
        OPEN,
        HALF_OPEN,
        DISABLED,
        FORCED_OPEN
    }
}
