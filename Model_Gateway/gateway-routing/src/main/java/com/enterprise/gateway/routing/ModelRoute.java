package com.enterprise.gateway.routing;

import com.enterprise.gateway.capabilities.ModelCapabilities;
import java.util.Objects;

/**
 * One way to serve a model profile: a concrete model on a concrete deployment.
 *
 * <p>This is the record that makes {@code enterprise-chat → Claude Enterprise →
 * claude-sonnet-5} a data structure rather than a diagram. An application names
 * the profile; the catalog holds these; nothing in between ever sees the
 * vendor's model name.
 *
 * @param deploymentId  the deployment serving it
 * @param providerModel the provider-native model name
 * @param capabilities  what that model can do, as published by the control plane
 * @param priority      order preference under {@link RoutingPolicy.Strategy#PRIORITY}; lower wins
 * @param weight        share under {@link RoutingPolicy.Strategy#WEIGHTED}
 */
public record ModelRoute(
        String deploymentId,
        String providerModel,
        ModelCapabilities capabilities,
        int priority,
        int weight) {

    public ModelRoute {
        Objects.requireNonNull(deploymentId, "deploymentId must not be null");
        Objects.requireNonNull(providerModel, "providerModel must not be null");
        capabilities = capabilities == null ? ModelCapabilities.MINIMAL : capabilities;
        if (weight < 0) {
            throw new IllegalArgumentException("weight must not be negative, got " + weight);
        }
    }

    public static ModelRoute of(String deploymentId, String providerModel, ModelCapabilities capabilities) {
        return new ModelRoute(deploymentId, providerModel, capabilities, 100, 1);
    }
}
