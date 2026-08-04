package com.enterprise.ai.resilience;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprise.ai.api.exception.BudgetExceededException;
import com.enterprise.ai.api.exception.ProviderException;
import com.enterprise.ai.config.SDKConfiguration;
import com.enterprise.ai.error.ErrorMapper;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class RetryPolicyTest {

    private RetryPolicy policy(int maxAttempts, boolean circuitBreaker) {
        return new RetryPolicy(SDKConfiguration.builder()
                .runtimeServiceUrl("http://localhost")
                .applicationId("test-app")
                .maxAttempts(maxAttempts)
                .initialBackoff(Duration.ofMillis(1))
                .backoffMultiplier(1.0d)
                .circuitBreakerEnabled(circuitBreaker)
                .failureRateThreshold(50f)
                .circuitBreakerWaitDuration(Duration.ofSeconds(1))
                .build());
    }

    @Test
    @DisplayName("retries a transient failure and returns the eventual success")
    void retriesTransientFailures() {
        AtomicInteger attempts = new AtomicInteger();

        String result = policy(3, false).execute("test", () -> {
            if (attempts.incrementAndGet() < 3) {
                throw new ProviderException("anthropic", 529, true, "overloaded");
            }
            return "recovered";
        });

        assertThat(result).isEqualTo("recovered");
        assertThat(attempts.get()).isEqualTo(3);
    }

    @Test
    @DisplayName("never retries a policy rejection")
    void doesNotRetryPolicyFailures() {
        AtomicInteger attempts = new AtomicInteger();

        // Retrying a refused budget cannot succeed; it just triples the load
        // during the incident that exhausted the budget in the first place.
        assertThatThrownBy(() -> policy(3, false).execute("test", () -> {
            attempts.incrementAndGet();
            throw new BudgetExceededException("tenant:acme", BigDecimal.TEN, BigDecimal.ONE);
        })).isInstanceOf(BudgetExceededException.class);

        assertThat(attempts.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("gives up after the configured number of attempts")
    void stopsAfterMaxAttempts() {
        AtomicInteger attempts = new AtomicInteger();

        assertThatThrownBy(() -> policy(2, false).execute("test", () -> {
            attempts.incrementAndGet();
            throw new ProviderException("openai", 503, true, "unavailable");
        })).isInstanceOf(ProviderException.class);

        assertThat(attempts.get()).isEqualTo(2);
    }

    @Test
    @DisplayName("opens the breaker under sustained failure and then fails fast")
    void opensCircuitBreaker() {
        RetryPolicy policy = policy(1, true);

        // Drive enough failures to satisfy the breaker's minimum sample size.
        for (int i = 0; i < 12; i++) {
            try {
                policy.execute("breaker-test", () -> {
                    throw new ProviderException("openai", 503, true, "unavailable");
                });
            } catch (RuntimeException expected) {
                // counted by the breaker
            }
        }

        assertThat(policy.circuitState("breaker-test")).isEqualTo(CircuitBreaker.State.OPEN);

        AtomicInteger calls = new AtomicInteger();
        assertThatThrownBy(() -> policy.execute("breaker-test", () -> {
            calls.incrementAndGet();
            return "should not run";
        })).isInstanceOf(ErrorMapper.RuntimeServiceException.class)
                .hasMessageContaining("circuit breaker");

        // Failing fast is the point: no load is added to a service already failing.
        assertThat(calls.get()).isZero();
    }

    @Test
    @DisplayName("policy rejections do not count toward the breaker's failure rate")
    void policyFailuresDoNotTripBreaker() {
        RetryPolicy policy = policy(1, true);

        for (int i = 0; i < 15; i++) {
            try {
                policy.execute("policy-test", () -> {
                    throw new BudgetExceededException("tenant:acme", BigDecimal.TEN, BigDecimal.ONE);
                });
            } catch (BudgetExceededException expected) {
                // a refused budget says nothing about the runtime service's health
            }
        }

        assertThat(policy.circuitState("policy-test")).isEqualTo(CircuitBreaker.State.CLOSED);
    }

    @Test
    @DisplayName("breakers are scoped per operation so streaming and chat fail independently")
    void breakersAreScopedPerOperation() {
        RetryPolicy policy = policy(1, true);

        for (int i = 0; i < 12; i++) {
            try {
                policy.execute("chat", () -> {
                    throw new ProviderException("openai", 503, true, "unavailable");
                });
            } catch (RuntimeException expected) {
                // counted against "chat" only
            }
        }

        assertThat(policy.circuitState("chat")).isEqualTo(CircuitBreaker.State.OPEN);
        assertThat(policy.circuitState("stream")).isEqualTo(CircuitBreaker.State.CLOSED);
    }
}
