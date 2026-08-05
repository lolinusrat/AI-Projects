package com.enterprise.gateway.api.catalog;

import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import com.enterprise.gateway.routing.ModelProfile;
import com.enterprise.gateway.token.ModelPrice;
import java.util.List;

/**
 * Where the catalog comes from.
 *
 * <p>The seam between this gateway and the AI Control Plane. The gateway reads a
 * catalog; it does not own one. Swapping {@link ConfigCatalogSource} for an
 * implementation that polls a control-plane API, or watches a Kubernetes
 * ConfigMap, or reads a published S3 object, changes one bean — routing,
 * pricing and the registries are all unaware.
 *
 * <p>That indirection is what makes the execution plane disposable in the sense
 * the platform architecture requires: no gateway instance holds authoritative
 * state, so any instance can be replaced without loss.
 */
public interface CatalogSource {

    /** A snapshot of the whole catalog. Called at startup and on each refresh. */
    Snapshot load();

    /**
     * One consistent view of the catalog.
     *
     * <p>All three parts are returned together and applied together, so a refresh
     * cannot leave a profile pointing at a deployment that has not arrived yet,
     * or a model priced against a rate card that no longer has it.
     *
     * @param deployments provider endpoints
     * @param profiles    logical models and their routes
     * @param prices      the rate card
     */
    record Snapshot(List<ProviderDeployment> deployments, List<ModelProfile> profiles, List<ModelPrice> prices) {

        public static final Snapshot EMPTY = new Snapshot(List.of(), List.of(), List.of());

        public Snapshot {
            deployments = deployments == null ? List.of() : List.copyOf(deployments);
            profiles = profiles == null ? List.of() : List.copyOf(profiles);
            prices = prices == null ? List.of() : List.copyOf(prices);
        }

        public boolean isEmpty() {
            return deployments.isEmpty() && profiles.isEmpty();
        }
    }
}
