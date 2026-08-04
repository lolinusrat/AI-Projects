package com.enterprise.ai.resilience;

import com.enterprise.ai.config.SDKConfiguration;
import com.enterprise.ai.error.ErrorMapper;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.github.resilience4j.core.IntervalFunction;
import io.github.resilience4j.retry.Retry;
import io.github.resilience4j.retry.RetryConfig;
import io.github.resilience4j.retry.RetryRegistry;
import java.util.function.Supplier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Retry and circuit breaking for calls to the Runtime Service, built on
 * Resilience4j.
 *
 * <p>Two decisions here matter more than the configuration values:
 *
 * <p><strong>Only retryable failures are retried.</strong> A budget rejection, a
 * guardrail block or a malformed request will fail identically on every attempt.
 * Retrying them turns one refused request into three, which is exactly the wrong
 * behaviour during the incident that caused the budget to blow in the first
 * place. {@link ErrorMapper#isRetryable(Throwable)} draws that line.
 *
 * <p><strong>The breaker is per-operation, not global.</strong> Streaming failing
 * should not open the breaker for blocking calls, and vice versa.
 */
public class RetryPolicy {

    private static final Logger log = LoggerFactory.getLogger(RetryPolicy.class);

    private final RetryRegistry retryRegistry;
    private final CircuitBreakerRegistry circuitBreakerRegistry;
    private final boolean circuitBreakerEnabled;

    public RetryPolicy(SDKConfiguration configuration) {
        this.circuitBreakerEnabled = configuration.circuitBreakerEnabled();

        RetryConfig retryConfig = RetryConfig.custom()
                .maxAttempts(configuration.maxAttempts())
                // Exponential backoff with jitter: without randomisation, every
                // instance in a fleet retries in lockstep and re-creates the spike
                // that caused the failure.
                .intervalFunction(IntervalFunction.ofExponentialRandomBackoff(
                        configuration.initialBackoff(), configuration.backoffMultiplier()))
                .retryOnException(ErrorMapper::isRetryable)
                .failAfterMaxAttempts(true)
                .build();
        this.retryRegistry = RetryRegistry.of(retryConfig);

        CircuitBreakerConfig breakerConfig = CircuitBreakerConfig.custom()
                .failureRateThreshold(configuration.failureRateThreshold())
                .waitDurationInOpenState(configuration.circuitBreakerWaitDuration())
                .slidingWindowType(CircuitBreakerConfig.SlidingWindowType.COUNT_BASED)
                .slidingWindowSize(20)
                .minimumNumberOfCalls(10)
                .permittedNumberOfCallsInHalfOpenState(3)
                // A refused budget is not evidence the runtime service is unhealthy,
                // so policy rejections must not count toward the failure rate.
                .recordException(ErrorMapper::isRetryable)
                .build();
        this.circuitBreakerRegistry = CircuitBreakerRegistry.of(breakerConfig);
    }

    /**
     * Executes {@code call} with retry and circuit breaking applied.
     *
     * @param operation logical operation name, used to scope the breaker and for logging
     * @param call      the work to perform
     * @param <T>       result type
     * @return the call's result
     * @throws com.enterprise.ai.api.exception.EnterpriseAIException the last failure, once attempts are exhausted
     */
    public <T> T execute(String operation, Supplier<T> call) {
        Supplier<T> decorated = call;

        if (circuitBreakerEnabled) {
            CircuitBreaker breaker = circuitBreakerRegistry.circuitBreaker(operation);
            decorated = CircuitBreaker.decorateSupplier(breaker, decorated);
        }

        Retry retry = retryRegistry.retry(operation);
        retry.getEventPublisher().onRetry(event -> log.warn(
                "retrying {} (attempt {} of {}) after: {}",
                operation, event.getNumberOfRetryAttempts() + 1, retry.getRetryConfig().getMaxAttempts(),
                event.getLastThrowable() == null ? "unknown" : event.getLastThrowable().toString()));

        try {
            return Retry.decorateSupplier(retry, decorated).get();
        } catch (CallNotPermittedException e) {
            // The breaker is open: fail fast rather than adding load to a service
            // that is already failing, and say so plainly in the message.
            throw new ErrorMapper.RuntimeServiceException(503, true,
                    "circuit breaker for '" + operation + "' is open; the runtime service is failing");
        }
    }

    /** Current breaker state for an operation, exposed for health checks and tests. */
    public CircuitBreaker.State circuitState(String operation) {
        return circuitBreakerRegistry.circuitBreaker(operation).getState();
    }
}
