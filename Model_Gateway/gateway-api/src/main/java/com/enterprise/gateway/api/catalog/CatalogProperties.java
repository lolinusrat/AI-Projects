package com.enterprise.gateway.api.catalog;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.lang.Nullable;

/**
 * The catalog, as configuration.
 *
 * <p>In a full deployment this state is authored, approved and versioned in the
 * AI Control Plane and published to the gateway, which caches it. Binding it
 * from configuration here gives the same shape through a source that needs no
 * control plane to exist — the gateway runs standalone, and
 * {@link CatalogSource} is the seam where a real publication feed replaces this
 * without anything downstream changing.
 *
 * <p>Note what is absent: no secrets. Credentials are references such as
 * {@code env:OPENAI_API_KEY}, resolved at request time, so this whole structure
 * is safe to commit, publish and paste into a support ticket.
 *
 * @param deployments provider endpoints this gateway can reach
 * @param profiles    logical models and the routes that serve them
 * @param prices      the rate card
 */
@ConfigurationProperties(prefix = "gateway.catalog")
public record CatalogProperties(
        @DefaultValue List<DeploymentConfig> deployments,
        @DefaultValue List<ProfileConfig> profiles,
        @DefaultValue List<PriceConfig> prices) {

    public CatalogProperties {
        deployments = deployments == null ? List.of() : List.copyOf(deployments);
        profiles = profiles == null ? List.of() : List.copyOf(profiles);
        prices = prices == null ? List.of() : List.copyOf(prices);
    }

    /**
     * One provider endpoint.
     *
     * @param id              unique deployment id
     * @param provider        which adapter serves it
     * @param baseUrl         root URL; omitted for Bedrock, whose endpoint the SDK derives
     * @param region          data-residency region
     * @param credential      how to authenticate
     * @param timeout         per-request ceiling
     * @param connectTimeout  TCP connect ceiling
     * @param requestsPerMinute RPM budget, 0 for unlimited
     * @param tokensPerMinute   TPM budget, 0 for unlimited
     * @param maxConcurrent     in-flight ceiling per gateway instance, 0 for unlimited
     * @param priority        tie-break among equal routes; lower wins
     * @param enabled         the kill switch
     * @param properties      adapter-specific settings
     */
    public record DeploymentConfig(
            String id,
            String provider,
            @Nullable String baseUrl,
            @DefaultValue("global") String region,
            @Nullable CredentialConfig credential,
            @DefaultValue("120s") Duration timeout,
            @DefaultValue("5s") Duration connectTimeout,
            @DefaultValue("0") int requestsPerMinute,
            @DefaultValue("0") int tokensPerMinute,
            @DefaultValue("0") int maxConcurrent,
            @DefaultValue("100") int priority,
            @DefaultValue("true") boolean enabled,
            @DefaultValue Map<String, String> properties) {
    }

    /**
     * How to authenticate to a deployment.
     *
     * @param type       {@code api-key}, {@code oauth2}, {@code aws-iam}, {@code azure-identity}, {@code none}
     * @param ref        pointer into a secret store, e.g. {@code env:OPENAI_API_KEY}
     * @param headerName header to place an API key in
     * @param sslBundle  Spring SSL bundle for mTLS, which composes with any type
     * @param properties scheme-specific settings — OAuth token URL, AWS region
     */
    public record CredentialConfig(
            @DefaultValue("none") String type,
            @Nullable String ref,
            @Nullable String headerName,
            @Nullable String sslBundle,
            @DefaultValue Map<String, String> properties) {
    }

    /**
     * One logical model.
     *
     * @param name        the name applications use
     * @param description shown on {@code /internal/models}
     * @param strategy    {@code PRIORITY}, {@code LOWEST_LATENCY}, {@code LOWEST_COST} or {@code WEIGHTED}
     * @param failover    whether a failed attempt may move to another route
     * @param maxAttempts ceiling on provider calls
     * @param pinRegion   whether a request may only be served from its own region
     * @param routes      the ways to serve it, in preference order
     */
    public record ProfileConfig(
            String name,
            @DefaultValue("") String description,
            @DefaultValue("PRIORITY") String strategy,
            @DefaultValue("true") boolean failover,
            @DefaultValue("3") int maxAttempts,
            @DefaultValue("false") boolean pinRegion,
            @DefaultValue List<RouteConfig> routes) {
    }

    /**
     * One route behind a profile.
     *
     * <p>{@code capabilities} is the published claim about the model, narrowed at
     * resolution time by what the adapter has actually implemented. Declaring a
     * capability the adapter lacks is therefore safe: the intersection removes it
     * and the route is simply not offered for requests that need it.
     *
     * @param deployment      which deployment serves it
     * @param model           the provider-native model name; for Azure, the deployment name
     * @param capabilities    capability names, lowercase
     * @param contextWindow   total tokens across input and output
     * @param maxOutputTokens generation ceiling
     * @param maxImages       images per request, 0 for no limit
     * @param maxImageBytes   decoded size ceiling per image, 0 for no limit
     * @param imageTypes      accepted media types; empty means unrestricted
     * @param priority        preference under the priority strategy
     * @param weight          share under the weighted strategy
     */
    public record RouteConfig(
            String deployment,
            String model,
            @DefaultValue List<String> capabilities,
            @DefaultValue("8192") int contextWindow,
            @DefaultValue("4096") int maxOutputTokens,
            @DefaultValue("0") int maxImages,
            @DefaultValue("0") long maxImageBytes,
            @DefaultValue List<String> imageTypes,
            @DefaultValue("100") int priority,
            @DefaultValue("1") int weight) {
    }

    /**
     * One model's rate card, per million tokens.
     *
     * @param provider    the provider these rates apply to
     * @param model       the provider-native model name
     * @param input       rate for non-cached input tokens
     * @param output      rate for generated tokens
     * @param cachedInput rate for cache reads; defaults to the input rate
     * @param cacheWrite  rate for cache writes; defaults to zero
     * @param currency    ISO-4217 code
     */
    public record PriceConfig(
            String provider,
            String model,
            BigDecimal input,
            BigDecimal output,
            @Nullable BigDecimal cachedInput,
            @Nullable BigDecimal cacheWrite,
            @DefaultValue("USD") String currency) {
    }
}
