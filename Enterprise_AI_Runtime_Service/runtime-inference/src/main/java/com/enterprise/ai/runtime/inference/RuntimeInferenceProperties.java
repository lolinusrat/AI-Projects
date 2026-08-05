package com.enterprise.ai.runtime.inference;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Connection and resilience settings for the Model Gateway.
 *
 * <p>Timeouts and attempt counts that vary per request come from the routing
 * policy instead, because they are a property of the use case rather than of the
 * deployment. What is here is transport: pool sizes, connect timeouts, backoff
 * shape and breaker thresholds.
 */
@ConfigurationProperties(prefix = "runtime.inference")
public class RuntimeInferenceProperties {

    /** Base URL of the Model Gateway. Required; the service will not start without it. */
    private String gatewayUrl = "http://localhost:8082";

    private Duration connectTimeout = Duration.ofSeconds(5);

    /**
     * Transport read timeout for blocking calls.
     *
     * <p>Applies to {@code /v1/chat} only. Streaming deliberately has none: a
     * stream may pause between tokens, and a read timeout severs healthy streams
     * mid-answer.
     */
    private Duration responseTimeout = Duration.ofSeconds(120);

    /** Connection pool size for gateway calls. */
    private int maxConnections = 200;

    private Duration initialBackoff = Duration.ofMillis(250);

    private double backoffMultiplier = 2.0d;

    /**
     * Randomisation applied to backoff, 0.0–1.0.
     *
     * <p>Without it every instance retries at the same moment and reproduces the
     * spike that caused the failure.
     */
    private double jitter = 0.5d;

    /** Percentage of calls that must fail before the breaker opens. */
    private float failureRateThreshold = 50.0f;

    /** How long the breaker stays open before admitting a probe. */
    private Duration breakerWaitDuration = Duration.ofSeconds(30);

    /** Calls sampled before the breaker will consider opening. */
    private int breakerSlidingWindowSize = 20;

    public String getGatewayUrl() {
        return gatewayUrl;
    }

    public void setGatewayUrl(String gatewayUrl) {
        this.gatewayUrl = gatewayUrl;
    }

    public Duration getConnectTimeout() {
        return connectTimeout;
    }

    public void setConnectTimeout(Duration connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    public Duration getResponseTimeout() {
        return responseTimeout;
    }

    public void setResponseTimeout(Duration responseTimeout) {
        this.responseTimeout = responseTimeout;
    }

    public int getMaxConnections() {
        return maxConnections;
    }

    public void setMaxConnections(int maxConnections) {
        this.maxConnections = maxConnections;
    }

    public Duration getInitialBackoff() {
        return initialBackoff;
    }

    public void setInitialBackoff(Duration initialBackoff) {
        this.initialBackoff = initialBackoff;
    }

    public double getBackoffMultiplier() {
        return backoffMultiplier;
    }

    public void setBackoffMultiplier(double backoffMultiplier) {
        this.backoffMultiplier = backoffMultiplier;
    }

    public double getJitter() {
        return jitter;
    }

    public void setJitter(double jitter) {
        this.jitter = jitter;
    }

    public float getFailureRateThreshold() {
        return failureRateThreshold;
    }

    public void setFailureRateThreshold(float failureRateThreshold) {
        this.failureRateThreshold = failureRateThreshold;
    }

    public Duration getBreakerWaitDuration() {
        return breakerWaitDuration;
    }

    public void setBreakerWaitDuration(Duration breakerWaitDuration) {
        this.breakerWaitDuration = breakerWaitDuration;
    }

    public int getBreakerSlidingWindowSize() {
        return breakerSlidingWindowSize;
    }

    public void setBreakerSlidingWindowSize(int breakerSlidingWindowSize) {
        this.breakerSlidingWindowSize = breakerSlidingWindowSize;
    }
}
