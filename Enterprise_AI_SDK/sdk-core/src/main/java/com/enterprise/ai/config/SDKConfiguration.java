package com.enterprise.ai.config;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;

/**
 * Resolved, immutable configuration for one SDK instance.
 *
 * <p>Everything the SDK needs to identify itself to the Enterprise AI Runtime
 * Service lives here. Note what is <em>absent</em>: no provider names, no model
 * names, no vendor API keys, no prompt text, no guardrail or routing policy.
 * Applications are not clients of model vendors — they are clients of the
 * platform. The Model Gateway owns the vendor relationships, and the control
 * plane owns the policy those calls are governed by.
 *
 * <p>Built by the auto-configuration from {@code enterprise-ai.*} properties, but
 * constructible directly so the SDK can be used outside Spring Boot.
 */
public final class SDKConfiguration {

    private final String runtimeServiceUrl;
    private final String applicationId;
    private final String useCase;
    private final String environment;
    private final String region;
    private final String modelProfile;
    private final Duration connectTimeout;
    private final Duration requestTimeout;
    private final int maxAttempts;
    private final Duration initialBackoff;
    private final double backoffMultiplier;
    private final boolean circuitBreakerEnabled;
    private final float failureRateThreshold;
    private final Duration circuitBreakerWaitDuration;
    private final boolean ragEnabledByDefault;
    private final boolean evaluationEnabled;
    private final boolean observabilityEnabled;
    private final Map<String, String> defaultTags;

    private SDKConfiguration(Builder b) {
        this.runtimeServiceUrl = Objects.requireNonNull(b.runtimeServiceUrl,
                "enterprise-ai.runtime-service.url must be configured");
        this.applicationId = Objects.requireNonNull(b.applicationId,
                "enterprise-ai.application.id must be configured");
        this.useCase = b.useCase;
        this.environment = b.environment;
        this.region = b.region;
        this.modelProfile = b.modelProfile;
        this.connectTimeout = b.connectTimeout;
        this.requestTimeout = b.requestTimeout;
        this.maxAttempts = b.maxAttempts;
        this.initialBackoff = b.initialBackoff;
        this.backoffMultiplier = b.backoffMultiplier;
        this.circuitBreakerEnabled = b.circuitBreakerEnabled;
        this.failureRateThreshold = b.failureRateThreshold;
        this.circuitBreakerWaitDuration = b.circuitBreakerWaitDuration;
        this.ragEnabledByDefault = b.ragEnabledByDefault;
        this.evaluationEnabled = b.evaluationEnabled;
        this.observabilityEnabled = b.observabilityEnabled;
        this.defaultTags = Map.copyOf(b.defaultTags);
    }

    public static Builder builder() {
        return new Builder();
    }

    /** Base URL of the Enterprise AI Runtime Service, e.g. {@code https://ai-runtime.internal}. */
    public String runtimeServiceUrl() { return runtimeServiceUrl; }

    /** Identifies the calling application in traces, metrics and chargeback. */
    public String applicationId() { return applicationId; }

    /** Default use case, overridable per request. */
    public String useCase() { return useCase; }

    public String environment() { return environment; }

    public String region() { return region; }

    /** Default routing profile requested from the gateway when a request names none. */
    public String modelProfile() { return modelProfile; }

    public Duration connectTimeout() { return connectTimeout; }

    /** Wall-clock budget for a single call to the runtime service. */
    public Duration requestTimeout() { return requestTimeout; }

    /** Total attempts including the first, across retries. */
    public int maxAttempts() { return maxAttempts; }

    public Duration initialBackoff() { return initialBackoff; }

    public double backoffMultiplier() { return backoffMultiplier; }

    public boolean circuitBreakerEnabled() { return circuitBreakerEnabled; }

    public float failureRateThreshold() { return failureRateThreshold; }

    public Duration circuitBreakerWaitDuration() { return circuitBreakerWaitDuration; }

    public boolean ragEnabledByDefault() { return ragEnabledByDefault; }

    public boolean evaluationEnabled() { return evaluationEnabled; }

    public boolean observabilityEnabled() { return observabilityEnabled; }

    /** Tags stamped onto every request from this application. */
    public Map<String, String> defaultTags() { return defaultTags; }

    @Override
    public String toString() {
        return "SDKConfiguration[application=" + applicationId + ", environment=" + environment
                + ", region=" + region + ", profile=" + modelProfile + ", runtime=" + runtimeServiceUrl + "]";
    }

    /** Fluent builder for {@link SDKConfiguration}. */
    public static final class Builder {

        private String runtimeServiceUrl;
        private String applicationId;
        private String useCase = "unspecified";
        private String environment = "local";
        private String region = "unknown";
        private String modelProfile = "enterprise-chat";
        private Duration connectTimeout = Duration.ofSeconds(5);
        private Duration requestTimeout = Duration.ofSeconds(60);
        private int maxAttempts = 3;
        private Duration initialBackoff = Duration.ofMillis(250);
        private double backoffMultiplier = 2.0d;
        private boolean circuitBreakerEnabled = true;
        private float failureRateThreshold = 50.0f;
        private Duration circuitBreakerWaitDuration = Duration.ofSeconds(30);
        private boolean ragEnabledByDefault = false;
        private boolean evaluationEnabled = true;
        private boolean observabilityEnabled = true;
        private Map<String, String> defaultTags = Map.of();

        public Builder runtimeServiceUrl(String runtimeServiceUrl) {
            this.runtimeServiceUrl = runtimeServiceUrl;
            return this;
        }

        public Builder applicationId(String applicationId) { this.applicationId = applicationId; return this; }
        public Builder useCase(String useCase) { this.useCase = useCase; return this; }
        public Builder environment(String environment) { this.environment = environment; return this; }
        public Builder region(String region) { this.region = region; return this; }
        public Builder modelProfile(String modelProfile) { this.modelProfile = modelProfile; return this; }
        public Builder connectTimeout(Duration connectTimeout) { this.connectTimeout = connectTimeout; return this; }
        public Builder requestTimeout(Duration requestTimeout) { this.requestTimeout = requestTimeout; return this; }
        public Builder maxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; return this; }
        public Builder initialBackoff(Duration initialBackoff) { this.initialBackoff = initialBackoff; return this; }
        public Builder backoffMultiplier(double multiplier) { this.backoffMultiplier = multiplier; return this; }

        public Builder circuitBreakerEnabled(boolean enabled) {
            this.circuitBreakerEnabled = enabled;
            return this;
        }

        public Builder failureRateThreshold(float threshold) {
            this.failureRateThreshold = threshold;
            return this;
        }

        public Builder circuitBreakerWaitDuration(Duration waitDuration) {
            this.circuitBreakerWaitDuration = waitDuration;
            return this;
        }

        public Builder ragEnabledByDefault(boolean enabled) { this.ragEnabledByDefault = enabled; return this; }
        public Builder evaluationEnabled(boolean enabled) { this.evaluationEnabled = enabled; return this; }
        public Builder observabilityEnabled(boolean enabled) { this.observabilityEnabled = enabled; return this; }
        public Builder defaultTags(Map<String, String> tags) { this.defaultTags = tags; return this; }

        public SDKConfiguration build() {
            return new SDKConfiguration(this);
        }
    }
}
