package com.enterprise.gateway.api.catalog;

import com.enterprise.gateway.auth.CredentialDescriptor;
import com.enterprise.gateway.capabilities.Capability;
import com.enterprise.gateway.capabilities.ModelCapabilities;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import com.enterprise.gateway.provider.catalog.RateLimits;
import com.enterprise.gateway.routing.ModelProfile;
import com.enterprise.gateway.routing.ModelRoute;
import com.enterprise.gateway.routing.RoutingPolicy;
import com.enterprise.gateway.token.ModelPrice;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Reads the catalog from Spring configuration.
 *
 * <p>The default source, and the one that makes the gateway runnable without a
 * control plane. Unrecognised capability names are skipped with a warning
 * rather than failing the load: a catalog published by a newer control plane
 * may name a capability this build has not learned, and refusing the whole
 * catalog over one unknown string would take the gateway down for a
 * forward-compatible change.
 */
public class ConfigCatalogSource implements CatalogSource {

    private static final Logger log = LoggerFactory.getLogger(ConfigCatalogSource.class);

    private final CatalogProperties properties;

    public ConfigCatalogSource(CatalogProperties properties) {
        this.properties = properties;
    }

    @Override
    public Snapshot load() {
        return new Snapshot(toDeployments(), toProfiles(), toPrices());
    }

    private List<ProviderDeployment> toDeployments() {
        List<ProviderDeployment> deployments = new ArrayList<>();
        for (CatalogProperties.DeploymentConfig config : properties.deployments()) {
            deployments.add(ProviderDeployment.builder(config.id(), config.provider())
                    .baseUrl(config.baseUrl())
                    .region(config.region())
                    .credential(toCredential(config.credential()))
                    .timeout(config.timeout())
                    .connectTimeout(config.connectTimeout())
                    .rateLimits(new RateLimits(config.requestsPerMinute(),
                            config.tokensPerMinute(), config.maxConcurrent()))
                    .priority(config.priority())
                    .enabled(config.enabled())
                    .properties(config.properties())
                    .build());
        }
        return deployments;
    }

    private CredentialDescriptor toCredential(CatalogProperties.CredentialConfig config) {
        if (config == null) {
            return CredentialDescriptor.NONE;
        }
        return new CredentialDescriptor(config.type(), config.ref(), config.headerName(),
                config.sslBundle(), config.properties());
    }

    private List<ModelProfile> toProfiles() {
        List<ModelProfile> profiles = new ArrayList<>();
        for (CatalogProperties.ProfileConfig config : properties.profiles()) {
            if (config.routes().isEmpty()) {
                log.warn("skipping model profile '{}': it declares no routes", config.name());
                continue;
            }
            List<ModelRoute> routes = config.routes().stream().map(this::toRoute).toList();
            profiles.add(new ModelProfile(config.name(), config.description(), routes, toPolicy(config)));
        }
        return profiles;
    }

    private ModelRoute toRoute(CatalogProperties.RouteConfig config) {
        return new ModelRoute(
                config.deployment(),
                config.model(),
                new ModelCapabilities(
                        toCapabilities(config.capabilities(), config.model()),
                        config.contextWindow(),
                        config.maxOutputTokens(),
                        config.maxImages(),
                        config.maxImageBytes(),
                        config.imageTypes()),
                config.priority(),
                config.weight());
    }

    private EnumSet<Capability> toCapabilities(List<String> names, String model) {
        EnumSet<Capability> capabilities = EnumSet.noneOf(Capability.class);
        for (String name : names) {
            try {
                capabilities.add(Capability.valueOf(name.trim().toUpperCase(Locale.ROOT)));
            } catch (IllegalArgumentException unknown) {
                log.warn("model '{}' declares unknown capability '{}'; ignoring it. "
                        + "This gateway build may predate the catalog.", model, name);
            }
        }
        return capabilities;
    }

    private RoutingPolicy toPolicy(CatalogProperties.ProfileConfig config) {
        RoutingPolicy.Strategy strategy;
        try {
            strategy = RoutingPolicy.Strategy.valueOf(config.strategy().trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException unknown) {
            log.warn("profile '{}' names unknown routing strategy '{}'; falling back to PRIORITY",
                    config.name(), config.strategy());
            strategy = RoutingPolicy.Strategy.PRIORITY;
        }
        return new RoutingPolicy(strategy, config.failover(), config.maxAttempts(), config.pinRegion());
    }

    private List<ModelPrice> toPrices() {
        List<ModelPrice> prices = new ArrayList<>();
        for (CatalogProperties.PriceConfig config : properties.prices()) {
            prices.add(new ModelPrice(config.provider(), config.model(), config.input(), config.output(),
                    config.cachedInput(), config.cacheWrite(), config.currency()));
        }
        return prices;
    }
}
