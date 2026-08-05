package com.enterprise.gateway.routing;

import java.util.List;
import java.util.Objects;

/**
 * A logical model, and everything that can serve it.
 *
 * <p>The unit of indirection the whole platform rests on. Applications name
 * {@code enterprise-chat}; the profile lists the routes; migrating between
 * vendors is an edit to this list. Nothing that consumes the gateway needs to
 * know it happened.
 *
 * @param name        the logical name applications use, e.g. {@code enterprise-chat}
 * @param description what the profile is for, shown on {@code /internal/models}
 * @param routes      ways to serve it, in the catalog's declared order
 * @param policy      how to choose among them
 */
public record ModelProfile(String name, String description, List<ModelRoute> routes, RoutingPolicy policy) {

    public ModelProfile {
        Objects.requireNonNull(name, "name must not be null");
        routes = List.copyOf(Objects.requireNonNull(routes, "routes must not be null"));
        description = description == null ? "" : description;
        policy = policy == null ? RoutingPolicy.DEFAULT : policy;
        if (routes.isEmpty()) {
            // A profile with no routes resolves to nothing and produces a confusing
            // "model not found" for a profile that visibly exists in the catalog.
            // Rejecting it here makes the catalog error obvious at load time.
            throw new IllegalArgumentException("model profile '" + name + "' declares no routes");
        }
    }

    public static ModelProfile of(String name, ModelRoute... routes) {
        return new ModelProfile(name, "", List.of(routes), RoutingPolicy.DEFAULT);
    }
}
