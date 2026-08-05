package com.enterprise.gateway.routing;

import com.enterprise.gateway.capabilities.ModelCapabilities;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import com.enterprise.gateway.provider.spi.ModelProvider;
import java.util.Objects;

/**
 * A fully resolved route: which adapter, which endpoint, which model.
 *
 * <p>The output of resolution and the input to execution. Everything ambiguous
 * about the request has been decided by the time one of these exists, which is
 * what keeps the execution path free of routing logic.
 *
 * <p>{@code priority} and {@code weight} are carried through from the route
 * rather than left behind in the catalog, because the router needs them to
 * order candidates and looking them back up would mean re-reading a catalog
 * that may have been replaced since resolution ran.
 *
 * @param modelProfile the logical name the caller asked for, carried for reporting
 * @param provider     the adapter that will speak the wire format
 * @param deployment   the endpoint to call
 * @param model        the provider-native model name
 * @param capabilities what that model can do, already intersected with the adapter's support
 * @param priority     order preference under the priority strategy; lower wins
 * @param weight       share under the weighted strategy
 */
public record ResolvedTarget(
        String modelProfile,
        ModelProvider provider,
        ProviderDeployment deployment,
        String model,
        ModelCapabilities capabilities,
        int priority,
        int weight) {

    public ResolvedTarget {
        Objects.requireNonNull(modelProfile, "modelProfile must not be null");
        Objects.requireNonNull(provider, "provider must not be null");
        Objects.requireNonNull(deployment, "deployment must not be null");
        Objects.requireNonNull(model, "model must not be null");
        Objects.requireNonNull(capabilities, "capabilities must not be null");
    }

    public String providerId() {
        return deployment.providerId();
    }

    public String deploymentId() {
        return deployment.deploymentId();
    }

    /** {@code provider/deployment}, as it appears in logs, metrics and routing trails. */
    public String qualifiedId() {
        return deployment.qualifiedId();
    }

    @Override
    public String toString() {
        return "ResolvedTarget[" + qualifiedId() + " → " + model + "]";
    }
}
