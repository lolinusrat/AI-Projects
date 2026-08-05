package com.enterprise.gateway.health;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.gateway.common.error.AuthenticationException;
import com.enterprise.gateway.common.error.CapabilityNotSupportedException;
import com.enterprise.gateway.common.error.ContextWindowExceededException;
import com.enterprise.gateway.common.error.InvalidRequestException;
import com.enterprise.gateway.common.error.ProviderErrorException;
import com.enterprise.gateway.common.error.ProviderMappingException;
import com.enterprise.gateway.common.error.ProviderRateLimitedException;
import com.enterprise.gateway.common.error.ProviderTimeoutException;
import com.enterprise.gateway.common.error.QuotaExceededException;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Which failures count as evidence of ill health is the most consequential
 * judgement in the health layer, and the one usually got wrong by counting
 * every non-2xx response.
 */
class HealthPolicyTest {

    @Test
    @DisplayName("rate limiting does not open a circuit")
    void rateLimitingIsNotIllHealth() {
        // A 429 means the provider is up and busy. Opening a breaker on it removes
        // capacity from a working provider at exactly the moment demand is highest,
        // turning a throttling event into an outage.
        assertThat(HealthPolicy.countsAgainstHealth(
                new ProviderRateLimitedException("provider", "slow down", Duration.ofSeconds(1)))).isFalse();

        assertThat(HealthPolicy.countsAgainstHealth(
                new QuotaExceededException("tenant:app", 100, Duration.ofSeconds(1)))).isFalse();
    }

    @Test
    @DisplayName("the caller's own bad request does not open a circuit")
    void callerFaultsAreNotIllHealth() {
        // One application looping on a malformed request would otherwise take a
        // healthy provider offline for every other application in the estate.
        assertThat(HealthPolicy.countsAgainstHealth(
                new CapabilityNotSupportedException("m", List.of("vision")))).isFalse();
        assertThat(HealthPolicy.countsAgainstHealth(
                new ContextWindowExceededException("m", 300_000, 200_000))).isFalse();
        assertThat(HealthPolicy.countsAgainstHealth(
                new InvalidRequestException("too many messages"))).isFalse();
    }

    @Test
    @DisplayName("timeouts and 5xx count against health")
    void serverFaultsAreIllHealth() {
        assertThat(HealthPolicy.countsAgainstHealth(
                new ProviderTimeoutException("openai", Duration.ofSeconds(30), null))).isTrue();
        assertThat(HealthPolicy.countsAgainstHealth(
                new ProviderErrorException("openai", 503, "unavailable", true))).isTrue();
    }

    @Test
    @DisplayName("a rejected credential counts, and should take the deployment out fast")
    void authenticationFailureIsIllHealth() {
        // Hammering a provider with a dead key produces nothing but audit noise on
        // their side, and the deployment genuinely cannot serve anything.
        assertThat(HealthPolicy.countsAgainstHealth(
                new AuthenticationException("openai", "key rejected"))).isTrue();
    }

    @Test
    @DisplayName("a mapping failure counts, because the adapter can no longer use the provider")
    void mappingFailureIsIllHealth() {
        assertThat(HealthPolicy.countsAgainstHealth(
                ProviderMappingException.response("openai", "shape changed", null))).isTrue();
    }

    @Test
    @DisplayName("an unrecognised throwable escaping an adapter is treated as ill health")
    void unknownFailuresAreIllHealth() {
        assertThat(HealthPolicy.countsAgainstHealth(new IllegalStateException("boom"))).isTrue();
    }
}
