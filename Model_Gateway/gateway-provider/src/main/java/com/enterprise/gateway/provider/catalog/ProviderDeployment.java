package com.enterprise.gateway.provider.catalog;

import com.enterprise.gateway.auth.CredentialDescriptor;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * One reachable endpoint of one provider.
 *
 * <p>Not the same thing as a provider. "Anthropic" is a provider; "Anthropic's
 * direct API in us-east-1 on the production account" and "Anthropic via Bedrock
 * in ap-southeast-2" are two deployments with different credentials, latencies,
 * quotas and data-residency properties. Routing operates on deployments,
 * because that is the granularity at which those things actually differ — and
 * because a data-residency rule that could only say "Anthropic" would be
 * unenforceable.
 *
 * @param deploymentId unique id, e.g. {@code anthropic-prod-us}
 * @param providerId   which adapter serves it, e.g. {@code anthropic}
 * @param baseUrl      root URL of the vendor API; null for SDK-based providers such as Bedrock
 * @param region       data-residency region this deployment sits in
 * @param credential   how to authenticate to it
 * @param timeout      per-request ceiling before {@link com.enterprise.gateway.common.error.ProviderTimeoutException}
 * @param connectTimeout TCP connect ceiling, kept short so a black-holed endpoint fails over fast
 * @param rateLimits   the gateway's throughput budget for it
 * @param priority     tie-break among otherwise equal routes; lower is preferred
 * @param enabled      whether the router may use it; the kill switch for a misbehaving vendor
 * @param properties   adapter-specific settings, e.g. Azure {@code apiVersion}
 */
public record ProviderDeployment(
        String deploymentId,
        String providerId,
        @Nullable String baseUrl,
        String region,
        CredentialDescriptor credential,
        Duration timeout,
        Duration connectTimeout,
        RateLimits rateLimits,
        int priority,
        boolean enabled,
        Map<String, String> properties) {

    /** Default per-request ceiling. Generous, because a long generation is not a hung one. */
    public static final Duration DEFAULT_TIMEOUT = Duration.ofSeconds(120);

    /** Default connect ceiling. Deliberately short: a TCP connect that slow will not recover. */
    public static final Duration DEFAULT_CONNECT_TIMEOUT = Duration.ofSeconds(5);

    public ProviderDeployment {
        Objects.requireNonNull(deploymentId, "deploymentId must not be null");
        Objects.requireNonNull(providerId, "providerId must not be null");
        credential = credential == null ? CredentialDescriptor.NONE : credential;
        region = region == null ? "global" : region;
        timeout = timeout == null ? DEFAULT_TIMEOUT : timeout;
        connectTimeout = connectTimeout == null ? DEFAULT_CONNECT_TIMEOUT : connectTimeout;
        rateLimits = rateLimits == null ? RateLimits.UNLIMITED : rateLimits;
        properties = properties == null ? Map.of() : Map.copyOf(properties);
    }

    public String property(String key, String defaultValue) {
        return properties.getOrDefault(key, defaultValue);
    }

    @Nullable
    public String property(String key) {
        return properties.get(key);
    }

    /** {@code provider/deployment}, the identifier used in logs, metrics and routing trails. */
    public String qualifiedId() {
        return providerId + "/" + deploymentId;
    }

    public static Builder builder(String deploymentId, String providerId) {
        return new Builder(deploymentId, providerId);
    }

    /** Fluent builder for {@link ProviderDeployment}. */
    public static final class Builder {

        private final String deploymentId;
        private final String providerId;
        private String baseUrl;
        private String region = "global";
        private CredentialDescriptor credential = CredentialDescriptor.NONE;
        private Duration timeout = DEFAULT_TIMEOUT;
        private Duration connectTimeout = DEFAULT_CONNECT_TIMEOUT;
        private RateLimits rateLimits = RateLimits.UNLIMITED;
        private int priority = 100;
        private boolean enabled = true;
        private Map<String, String> properties = Map.of();

        private Builder(String deploymentId, String providerId) {
            this.deploymentId = deploymentId;
            this.providerId = providerId;
        }

        public Builder baseUrl(String v) { this.baseUrl = v; return this; }
        public Builder region(String v) { this.region = v; return this; }
        public Builder credential(CredentialDescriptor v) { this.credential = v; return this; }
        public Builder timeout(Duration v) { this.timeout = v; return this; }
        public Builder connectTimeout(Duration v) { this.connectTimeout = v; return this; }
        public Builder rateLimits(RateLimits v) { this.rateLimits = v; return this; }
        public Builder priority(int v) { this.priority = v; return this; }
        public Builder enabled(boolean v) { this.enabled = v; return this; }
        public Builder properties(Map<String, String> v) { this.properties = v; return this; }

        public ProviderDeployment build() {
            return new ProviderDeployment(deploymentId, providerId, baseUrl, region, credential,
                    timeout, connectTimeout, rateLimits, priority, enabled, properties);
        }
    }
}
