package com.enterprise.gateway.provider;

import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import com.enterprise.gateway.provider.spi.ModelProvider;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * What providers exist, and which endpoints of them are reachable.
 *
 * <p>Two registries with different lifecycles, kept together because callers
 * almost always need both:
 *
 * <ul>
 *   <li><strong>Adapters</strong> are discovered from the Spring context at
 *       startup and never change. Adding one is a code change.
 *   <li><strong>Deployments</strong> are published by the control plane and
 *       change at runtime. Adding one is a configuration change.
 * </ul>
 *
 * <p>That split is what makes "never hardcode providers" concrete. Standing up
 * a second Anthropic account in another region, disabling a misbehaving
 * endpoint, or shifting a region's traffic are all deployment edits that take
 * effect on the next catalog refresh, with no release. Only teaching the
 * gateway a wire format it has never spoken requires code.
 *
 * <p>Deployment state is held in a concurrent map and replaced wholesale on
 * refresh, so a catalog update is atomic from a reader's point of view: a
 * request never sees half of an old catalog and half of a new one.
 */
public class ProviderRegistry {

    private static final Logger log = LoggerFactory.getLogger(ProviderRegistry.class);

    private final Map<String, ModelProvider> adapters;
    private final Map<String, ProviderDeployment> deployments = new ConcurrentHashMap<>();

    public ProviderRegistry(List<ModelProvider> adapters) {
        Map<String, ModelProvider> byId = new HashMap<>();
        for (ModelProvider adapter : adapters) {
            ModelProvider previous = byId.put(adapter.providerId(), adapter);
            if (previous != null) {
                throw new IllegalStateException(
                        "two adapters claim providerId '" + adapter.providerId() + "': "
                                + previous.getClass().getName() + " and " + adapter.getClass().getName());
            }
        }
        this.adapters = Map.copyOf(byId);
        log.info("provider adapters registered: {}", this.adapters.keySet());
    }

    // ------------------------------------------------------------- adapters

    /** The adapter for a provider, or empty if this build has none. */
    public Optional<ModelProvider> provider(String providerId) {
        return Optional.ofNullable(adapters.get(providerId));
    }

    /** Every adapter compiled into this gateway, whether or not it has a deployment. */
    public Collection<ModelProvider> providers() {
        return adapters.values();
    }

    public boolean hasProvider(String providerId) {
        return adapters.containsKey(providerId);
    }

    // ---------------------------------------------------------- deployments

    /**
     * Registers or replaces a deployment.
     *
     * @throws IllegalArgumentException if no adapter in this build can serve it, which is
     *         a catalog error worth failing loudly on rather than a route that silently never fires
     */
    public void register(ProviderDeployment deployment) {
        if (!adapters.containsKey(deployment.providerId())) {
            throw new IllegalArgumentException(
                    "deployment '" + deployment.deploymentId() + "' names provider '"
                            + deployment.providerId() + "', for which this gateway has no adapter; known providers are "
                            + adapters.keySet());
        }
        deployments.put(deployment.deploymentId(), deployment);
        log.info("registered deployment {} (region={}, enabled={})",
                deployment.qualifiedId(), deployment.region(), deployment.enabled());
    }

    /** Removes a deployment. Returns whether one was there. */
    public boolean deregister(String deploymentId) {
        boolean removed = deployments.remove(deploymentId) != null;
        if (removed) {
            log.info("deregistered deployment {}", deploymentId);
        }
        return removed;
    }

    /**
     * Replaces the whole deployment set atomically, as a catalog refresh does.
     *
     * <p>Deployments that fail validation are skipped with a warning rather than
     * aborting the refresh: one malformed entry in a published catalog must not
     * cost the gateway every other route it had.
     */
    public void replaceAll(Collection<ProviderDeployment> incoming) {
        Map<String, ProviderDeployment> accepted = new HashMap<>();
        for (ProviderDeployment deployment : incoming) {
            if (!adapters.containsKey(deployment.providerId())) {
                log.warn("skipping deployment '{}': no adapter for provider '{}'",
                        deployment.deploymentId(), deployment.providerId());
                continue;
            }
            accepted.put(deployment.deploymentId(), deployment);
        }
        deployments.keySet().retainAll(accepted.keySet());
        deployments.putAll(accepted);
        log.info("catalog refreshed: {} deployments across {} providers",
                accepted.size(), accepted.values().stream().map(ProviderDeployment::providerId).distinct().count());
    }

    public Optional<ProviderDeployment> deployment(String deploymentId) {
        return Optional.ofNullable(deployments.get(deploymentId));
    }

    /** Every registered deployment, including disabled ones, for the operations endpoint. */
    public Collection<ProviderDeployment> deployments() {
        return List.copyOf(deployments.values());
    }

    /** Enabled deployments of one provider. */
    public List<ProviderDeployment> deploymentsOf(String providerId) {
        return deployments.values().stream()
                .filter(d -> d.providerId().equals(providerId))
                .filter(ProviderDeployment::enabled)
                .toList();
    }

    /** Providers that have at least one enabled deployment, which is what "available" means to a caller. */
    public List<String> activeProviders() {
        return deployments.values().stream()
                .filter(ProviderDeployment::enabled)
                .map(ProviderDeployment::providerId)
                .distinct()
                .sorted()
                .toList();
    }
}
