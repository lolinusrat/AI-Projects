package com.enterprise.ai.autoconfigure;

import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Externalised configuration for the Enterprise AI SDK, bound from
 * {@code enterprise-ai.*}.
 *
 * <p>Notice what an application team is <em>not</em> asked for: no vendor API
 * keys, no model names, no endpoint per provider. The only credential here
 * authenticates the application to its own platform.
 */
@ConfigurationProperties(prefix = "enterprise-ai")
public class EnterpriseAIProperties {

    /** Whether the SDK is active. Set to false to disable it without removing the dependency. */
    private boolean enabled = true;

    private final Application application = new Application();
    private final RuntimeService runtimeService = new RuntimeService();
    private final Auth auth = new Auth();
    private final Resilience resilience = new Resilience();
    private final Toggle rag = new Toggle(false);
    private final Toggle evaluation = new Toggle(true);
    private final Toggle observability = new Toggle(true);

    /** Use case this application's calls serve, e.g. {@code customer-summary}. */
    private String useCase = "unspecified";

    /** Deployment environment, e.g. {@code production}. */
    private String environment = "local";

    /** Deployment region, e.g. {@code australia}. */
    private String region = "unknown";

    /** Routing profile requested when a call names none, e.g. {@code enterprise-chat}. */
    private String modelProfile = "enterprise-chat";

    /** Tags added to every request from this application. */
    private Map<String, String> tags = new LinkedHashMap<>();

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }

    public Application getApplication() { return application; }
    public RuntimeService getRuntimeService() { return runtimeService; }
    public Auth getAuth() { return auth; }
    public Resilience getResilience() { return resilience; }
    public Toggle getRag() { return rag; }
    public Toggle getEvaluation() { return evaluation; }
    public Toggle getObservability() { return observability; }

    public String getUseCase() { return useCase; }
    public void setUseCase(String useCase) { this.useCase = useCase; }

    public String getEnvironment() { return environment; }
    public void setEnvironment(String environment) { this.environment = environment; }

    public String getRegion() { return region; }
    public void setRegion(String region) { this.region = region; }

    public String getModelProfile() { return modelProfile; }
    public void setModelProfile(String modelProfile) { this.modelProfile = modelProfile; }

    public Map<String, String> getTags() { return tags; }
    public void setTags(Map<String, String> tags) { this.tags = tags; }

    /** Identity of the calling application. */
    public static class Application {

        /** Application identifier used in traces, metrics and chargeback. Required. */
        private String id;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
    }

    /** Connection settings for the Enterprise AI Runtime Service. */
    public static class RuntimeService {

        /** Base URL of the runtime service. Required. */
        private String url;

        /** How long to wait for a connection to be established. */
        private Duration connectTimeout = Duration.ofSeconds(5);

        /** Wall-clock budget for a single blocking call. Not applied to streams. */
        private Duration requestTimeout = Duration.ofSeconds(60);

        /**
         * Name of an SSL bundle to use for the connection. Supplying one whose
         * keystore holds a client certificate is how mTLS is enabled.
         */
        private String sslBundle;

        public String getUrl() { return url; }
        public void setUrl(String url) { this.url = url; }

        public Duration getConnectTimeout() { return connectTimeout; }
        public void setConnectTimeout(Duration connectTimeout) { this.connectTimeout = connectTimeout; }

        public Duration getRequestTimeout() { return requestTimeout; }
        public void setRequestTimeout(Duration requestTimeout) { this.requestTimeout = requestTimeout; }

        public String getSslBundle() { return sslBundle; }
        public void setSslBundle(String sslBundle) { this.sslBundle = sslBundle; }
    }

    /** How the application authenticates to the runtime service. */
    public static class Auth {

        /** Authentication scheme. */
        private Type type = Type.NONE;

        /** Static credential, used when {@code type} is {@code api-key}. */
        private String apiKey;

        /** Header the credential is sent in. */
        private String headerName = "Authorization";

        /** Prefix prepended to the credential, e.g. {@code "Bearer "}. */
        private String headerPrefix = "Bearer ";

        /**
         * Registration id of a Spring Security OAuth2 client, used when
         * {@code type} is {@code oauth2}.
         */
        private String clientRegistrationId;

        public Type getType() { return type; }
        public void setType(Type type) { this.type = type; }

        public String getApiKey() { return apiKey; }
        public void setApiKey(String apiKey) { this.apiKey = apiKey; }

        public String getHeaderName() { return headerName; }
        public void setHeaderName(String headerName) { this.headerName = headerName; }

        public String getHeaderPrefix() { return headerPrefix; }
        public void setHeaderPrefix(String headerPrefix) { this.headerPrefix = headerPrefix; }

        public String getClientRegistrationId() { return clientRegistrationId; }
        public void setClientRegistrationId(String clientRegistrationId) {
            this.clientRegistrationId = clientRegistrationId;
        }

        /** Supported authentication schemes. */
        public enum Type {

            /** No credentials; only appropriate for local development or pure mTLS. */
            NONE,

            /** A static key or token from configuration or a secret store. */
            API_KEY,

            /** An OAuth2 client-credentials token, refreshed automatically. */
            OAUTH2
        }
    }

    /** Retry, backoff and circuit breaker settings. */
    public static class Resilience {

        /** Total attempts including the first. */
        private int maxAttempts = 3;

        /** Delay before the first retry; subsequent delays grow by the multiplier. */
        private Duration initialBackoff = Duration.ofMillis(250);

        /** Growth factor applied to the backoff between attempts. */
        private double backoffMultiplier = 2.0d;

        private final CircuitBreaker circuitBreaker = new CircuitBreaker();

        public int getMaxAttempts() { return maxAttempts; }
        public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }

        public Duration getInitialBackoff() { return initialBackoff; }
        public void setInitialBackoff(Duration initialBackoff) { this.initialBackoff = initialBackoff; }

        public double getBackoffMultiplier() { return backoffMultiplier; }
        public void setBackoffMultiplier(double backoffMultiplier) { this.backoffMultiplier = backoffMultiplier; }

        public CircuitBreaker getCircuitBreaker() { return circuitBreaker; }

        /** Circuit breaker settings. */
        public static class CircuitBreaker {

            /** Whether to trip a breaker when the runtime service is failing. */
            private boolean enabled = true;

            /** Failure percentage at which the breaker opens. */
            private float failureRateThreshold = 50.0f;

            /** How long the breaker stays open before probing again. */
            private Duration waitDuration = Duration.ofSeconds(30);

            public boolean isEnabled() { return enabled; }
            public void setEnabled(boolean enabled) { this.enabled = enabled; }

            public float getFailureRateThreshold() { return failureRateThreshold; }
            public void setFailureRateThreshold(float threshold) { this.failureRateThreshold = threshold; }

            public Duration getWaitDuration() { return waitDuration; }
            public void setWaitDuration(Duration waitDuration) { this.waitDuration = waitDuration; }
        }
    }

    /** A simple on/off feature switch. */
    public static class Toggle {

        private boolean enabled;

        public Toggle(boolean defaultValue) {
            this.enabled = defaultValue;
        }

        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
    }
}
