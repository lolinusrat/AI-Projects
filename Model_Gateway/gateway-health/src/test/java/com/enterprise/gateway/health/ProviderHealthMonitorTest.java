package com.enterprise.gateway.health;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.gateway.common.error.ProviderErrorException;
import com.enterprise.gateway.common.error.ProviderRateLimitedException;
import com.enterprise.gateway.common.model.ProviderHealth;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ProviderHealthMonitorTest {

    private ProviderHealthMonitor monitor;

    @BeforeEach
    void setUp() {
        monitor = new ProviderHealthMonitor();
    }

    @Test
    @DisplayName("an unobserved deployment starts routable rather than offline")
    void startsOptimistic() {
        ProviderHealth health = monitor.healthOf("openai", "prod");

        assertThat(health.state()).isEqualTo(ProviderHealth.State.HEALTHY);
        assertThat(health.routable()).isTrue();
    }

    @Test
    @DisplayName("sustained failures open the circuit and take the deployment out of rotation")
    void opensCircuitOnSustainedFailure() {
        for (int i = 0; i < 20; i++) {
            monitor.recordFailure("openai", "prod", Duration.ofMillis(50),
                    new ProviderErrorException("openai", 503, "unavailable", true));
        }

        ProviderHealth health = monitor.healthOf("openai", "prod");
        assertThat(health.state()).isEqualTo(ProviderHealth.State.OFFLINE);
        assertThat(health.routable()).isFalse();
        assertThat(monitor.permits("openai", "prod")).isFalse();
    }

    @Test
    @DisplayName("rate limiting never opens the circuit, however much of it there is")
    void rateLimitingDoesNotOpenCircuit() {
        for (int i = 0; i < 50; i++) {
            monitor.recordFailure("openai", "prod", Duration.ofMillis(10),
                    new ProviderRateLimitedException("provider", "429", Duration.ofSeconds(1)));
        }

        // Saturation is a routing input handled by the limiter and by failover,
        // not a health signal. A breaker opening here would remove a working
        // provider precisely when it is most in demand.
        assertThat(monitor.permits("openai", "prod")).isTrue();
        assertThat(monitor.healthOf("openai", "prod").routable()).isTrue();
    }

    @Test
    @DisplayName("a partial failure rate reports degraded, which is still routable")
    void reportsDegraded() {
        for (int i = 0; i < 16; i++) {
            monitor.recordSuccess("openai", "prod", Duration.ofMillis(100));
        }
        for (int i = 0; i < 4; i++) {
            monitor.recordFailure("openai", "prod", Duration.ofMillis(100),
                    new ProviderErrorException("openai", 500, "flaky", true));
        }

        ProviderHealth health = monitor.healthOf("openai", "prod");
        assertThat(health.state()).isEqualTo(ProviderHealth.State.DEGRADED);
        // Degraded still takes traffic: during a partial vendor incident a slow
        // answer beats a clean failure.
        assertThat(health.routable()).isTrue();
    }

    @Test
    @DisplayName("tracks average latency, which Resilience4j's own metrics do not expose")
    void tracksLatency() {
        for (int i = 0; i < 10; i++) {
            monitor.recordSuccess("openai", "prod", Duration.ofMillis(200));
        }

        assertThat(monitor.healthOf("openai", "prod").averageLatency())
                .isBetween(Duration.ofMillis(100), Duration.ofMillis(250));
    }

    @Test
    @DisplayName("an operator can force a deployment offline and bring it back")
    void supportsManualKillSwitch() {
        monitor.forceOpen("anthropic", "prod");
        assertThat(monitor.permits("anthropic", "prod")).isFalse();
        assertThat(monitor.healthOf("anthropic", "prod").circuitState())
                .isEqualTo(ProviderHealth.CircuitState.FORCED_OPEN);

        monitor.reset("anthropic", "prod");
        assertThat(monitor.permits("anthropic", "prod")).isTrue();
    }

    @Test
    @DisplayName("deployments of one provider have independent health")
    void deploymentsAreIndependent() {
        for (int i = 0; i < 20; i++) {
            monitor.recordFailure("anthropic", "us", Duration.ofMillis(10),
                    new ProviderErrorException("anthropic", 503, "down", true));
        }

        assertThat(monitor.permits("anthropic", "us")).isFalse();
        assertThat(monitor.permits("anthropic", "eu")).isTrue();
    }
}
