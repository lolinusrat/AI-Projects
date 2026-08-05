package com.enterprise.gateway.health;

import com.enterprise.gateway.common.model.ProviderHealth;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The gateway's live view of every deployment, derived from real traffic.
 *
 * <p>Health comes from the outcome of requests the gateway actually made, not
 * from a vendor status page or a synthetic probe. That is a much stronger
 * signal: a vendor reporting itself green while returning 529s to <em>this</em>
 * account is, for routing purposes, down — and only observed traffic knows
 * that.
 *
 * <p>Each deployment gets a Resilience4j circuit breaker, and the breaker's own
 * metrics are the source of truth for health rather than a second set of
 * counters kept alongside it. Two independent tallies of the same events
 * inevitably disagree, and then nobody can say which one routing is acting on.
 *
 * <h2>Three states, not two</h2>
 *
 * <p>{@link ProviderHealth.State#DEGRADED} exists so that "worse than the
 * others" and "unusable" are different answers. A degraded deployment still
 * takes traffic when nothing healthy is available, which is the difference
 * between a slow response and a failed one during a partial vendor incident.
 */
public class ProviderHealthMonitor {

    private static final Logger log = LoggerFactory.getLogger(ProviderHealthMonitor.class);

    /** Failure percentage at which a closed breaker's deployment is reported degraded. */
    public static final float DEGRADED_FAILURE_RATE = 10.0f;

    /** Failure percentage at which the breaker opens. */
    public static final float OPEN_FAILURE_RATE = 50.0f;

    /** Calls slower than this count as failures for the slow-call rate. */
    public static final Duration SLOW_CALL_THRESHOLD = Duration.ofSeconds(60);

    private final CircuitBreakerRegistry registry;
    private final Map<String, Observations> observed = new ConcurrentHashMap<>();

    public ProviderHealthMonitor() {
        this(CircuitBreakerRegistry.of(defaultConfig()));
    }

    public ProviderHealthMonitor(CircuitBreakerRegistry registry) {
        this.registry = registry;
    }

    /**
     * The breaker configuration applied to every deployment.
     *
     * <p>Count-based rather than time-based windows, because a low-traffic
     * deployment in a time window can sit on a 100% failure rate computed from
     * one unlucky call. Requiring a minimum number of calls means the breaker
     * acts on evidence rather than on noise.
     *
     * <p>{@code permittedNumberOfCallsInHalfOpenState} is small on purpose:
     * probing recovery with a handful of real requests risks a handful of real
     * failures, and there is no reason to risk more than that.
     */
    public static CircuitBreakerConfig defaultConfig() {
        return CircuitBreakerConfig.custom()
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(50)
                .minimumNumberOfCalls(10)
                .failureRateThreshold(OPEN_FAILURE_RATE)
                .slowCallRateThreshold(80.0f)
                .slowCallDurationThreshold(SLOW_CALL_THRESHOLD)
                .waitDurationInOpenState(Duration.ofSeconds(30))
                .permittedNumberOfCallsInHalfOpenState(3)
                .automaticTransitionFromOpenToHalfOpenEnabled(true)
                // Only failures this policy considers evidence of ill health count.
                // Without this the breaker would open on a caller's malformed request.
                .recordException(HealthPolicy::countsAgainstHealth)
                .build();
    }

    /** The breaker for a deployment, created on first use. */
    public CircuitBreaker breakerFor(String providerId, String deploymentId) {
        return registry.circuitBreaker(key(providerId, deploymentId));
    }

    /** Whether the breaker will currently permit a call. Checked before routing to a deployment. */
    public boolean permits(String providerId, String deploymentId) {
        CircuitBreaker.State state = breakerFor(providerId, deploymentId).getState();
        return state != CircuitBreaker.State.OPEN && state != CircuitBreaker.State.FORCED_OPEN;
    }

    // ------------------------------------------------------------ recording

    /** Records a successful call. */
    public void recordSuccess(String providerId, String deploymentId, Duration latency) {
        breakerFor(providerId, deploymentId).onSuccess(latency.toNanos(), TimeUnit.NANOSECONDS);
        observations(providerId, deploymentId).recordSuccess(latency);
    }

    /**
     * Records a failed call.
     *
     * <p>Failures the policy discounts are still passed to the breaker's
     * {@code onError}, because the breaker's own {@code recordException}
     * predicate decides whether to count them. Filtering here as well would mean
     * the same decision lived in two places.
     */
    public void recordFailure(String providerId, String deploymentId, Duration latency, Throwable failure) {
        breakerFor(providerId, deploymentId).onError(latency.toNanos(), TimeUnit.NANOSECONDS, failure);
        if (HealthPolicy.countsAgainstHealth(failure)) {
            observations(providerId, deploymentId).recordFailure(latency, failure.getClass().getSimpleName());
        }
    }

    /** Folds an out-of-band probe result in, for deployments with no live traffic. */
    public void recordProbe(ProviderHealth probed) {
        if (probed.state() == ProviderHealth.State.OFFLINE) {
            breakerFor(probed.providerId(), probed.deploymentId()).transitionToOpenState();
            log.warn("probe reported {} offline: {}",
                    probed.providerId() + "/" + probed.deploymentId(), probed.detail());
        }
    }

    // ------------------------------------------------------------- reporting

    /** The current view of one deployment. */
    public ProviderHealth healthOf(String providerId, String deploymentId) {
        CircuitBreaker breaker = breakerFor(providerId, deploymentId);
        CircuitBreaker.Metrics metrics = breaker.getMetrics();
        CircuitBreaker.State state = breaker.getState();

        float failureRate = metrics.getFailureRate();
        // Resilience4j reports -1 until the window has enough calls to be meaningful.
        double successRate = failureRate < 0 ? 1.0 : (100.0f - failureRate) / 100.0;

        Observations observed = observations(providerId, deploymentId);

        return new ProviderHealth(
                providerId,
                deploymentId,
                stateFrom(state, failureRate),
                successRate,
                observed.averageLatency(),
                metrics.getNumberOfFailedCalls(),
                circuitStateFrom(state),
                observed.observedAt(),
                observed.detail());
    }

    /** Every deployment observed so far. */
    public List<ProviderHealth> all() {
        return registry.getAllCircuitBreakers().stream()
                .map(breaker -> {
                    String[] parts = breaker.getName().split("/", 2);
                    return healthOf(parts[0], parts.length > 1 ? parts[1] : "");
                })
                .toList();
    }

    /** Forces a deployment offline, the manual kill switch for a misbehaving vendor. */
    public void forceOpen(String providerId, String deploymentId) {
        breakerFor(providerId, deploymentId).transitionToForcedOpenState();
        log.warn("deployment {} forced offline by an operator", key(providerId, deploymentId));
    }

    /** Returns a forced-open deployment to normal operation. */
    public void reset(String providerId, String deploymentId) {
        breakerFor(providerId, deploymentId).reset();
        observed.remove(key(providerId, deploymentId));
        log.info("deployment {} health reset", key(providerId, deploymentId));
    }

    private Observations observations(String providerId, String deploymentId) {
        return observed.computeIfAbsent(key(providerId, deploymentId), k -> new Observations());
    }

    private static ProviderHealth.State stateFrom(CircuitBreaker.State state, float failureRate) {
        return switch (state) {
            case OPEN, FORCED_OPEN -> ProviderHealth.State.OFFLINE;
            // A half-open breaker is being tested with a trickle of live traffic.
            // Routable, but only when nothing healthy is available.
            case HALF_OPEN -> ProviderHealth.State.DEGRADED;
            case DISABLED, METRICS_ONLY -> ProviderHealth.State.HEALTHY;
            case CLOSED -> failureRate >= DEGRADED_FAILURE_RATE
                    ? ProviderHealth.State.DEGRADED
                    : ProviderHealth.State.HEALTHY;
        };
    }

    private static ProviderHealth.CircuitState circuitStateFrom(CircuitBreaker.State state) {
        return switch (state) {
            case OPEN -> ProviderHealth.CircuitState.OPEN;
            case FORCED_OPEN -> ProviderHealth.CircuitState.FORCED_OPEN;
            case HALF_OPEN -> ProviderHealth.CircuitState.HALF_OPEN;
            case DISABLED, METRICS_ONLY -> ProviderHealth.CircuitState.DISABLED;
            case CLOSED -> ProviderHealth.CircuitState.CLOSED;
        };
    }

    private static String key(String providerId, String deploymentId) {
        return providerId + "/" + deploymentId;
    }

    /**
     * Latency and last-failure detail for one deployment.
     *
     * <p>Resilience4j's breaker metrics deliberately expose rates rather than
     * timings, so mean latency is kept here. An exponentially weighted moving
     * average rather than a running mean: a deployment that was slow an hour ago
     * and is fast now should read as fast, and a plain mean over all time takes
     * hours to forget an incident. The weight favours recent calls enough to
     * track a real change within tens of requests.
     *
     * <p>Fields are written under the instance monitor and read the same way.
     * Contention is negligible — one short critical section per provider call,
     * against a network round trip measured in seconds.
     */
    private static final class Observations {

        private static final double ALPHA = 0.2;

        private double latencyNanos;
        private Instant at = Instant.now();
        private String detail = "no observations yet";

        synchronized void recordSuccess(Duration latency) {
            updateLatency(latency);
            this.at = Instant.now();
            this.detail = null;
        }

        synchronized void recordFailure(Duration latency, String failureType) {
            updateLatency(latency);
            this.at = Instant.now();
            this.detail = "last failure: " + failureType;
        }

        private void updateLatency(Duration latency) {
            double sample = latency.toNanos();
            latencyNanos = latencyNanos == 0 ? sample : (ALPHA * sample) + ((1 - ALPHA) * latencyNanos);
        }

        synchronized Duration averageLatency() {
            return Duration.ofNanos((long) latencyNanos);
        }

        synchronized Instant observedAt() {
            return at;
        }

        synchronized String detail() {
            return detail;
        }
    }
}
