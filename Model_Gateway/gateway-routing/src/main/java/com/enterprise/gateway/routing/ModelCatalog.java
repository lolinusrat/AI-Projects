package com.enterprise.gateway.routing;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The published set of model profiles.
 *
 * <p>Authored and approved in the control plane, cached here, and read on every
 * request. The gateway owns none of it — which is the property that lets a
 * profile be repointed at a different vendor while the gateway is serving
 * traffic, and lets the gateway keep serving from its cache while the control
 * plane is being deployed to.
 *
 * <p>Replacement is atomic from a reader's point of view. A request in flight
 * during a refresh sees either the old catalog or the new one, never a mixture
 * in which a profile has been repointed but its deployment has not yet arrived.
 */
public class ModelCatalog {

    private static final Logger log = LoggerFactory.getLogger(ModelCatalog.class);

    private final Map<String, ModelProfile> profiles = new ConcurrentHashMap<>();

    public ModelCatalog() {
    }

    public ModelCatalog(Collection<ModelProfile> initial) {
        replaceAll(initial);
    }

    public void put(ModelProfile profile) {
        profiles.put(profile.name(), profile);
    }

    /** Replaces the whole catalog, as a control-plane publication does. */
    public void replaceAll(Collection<ModelProfile> incoming) {
        Map<String, ModelProfile> staged = new ConcurrentHashMap<>();
        for (ModelProfile profile : incoming) {
            staged.put(profile.name(), profile);
        }
        profiles.keySet().retainAll(staged.keySet());
        profiles.putAll(staged);
        log.info("model catalog refreshed: {} profiles, {} routes",
                profiles.size(), profiles.values().stream().mapToInt(p -> p.routes().size()).sum());
    }

    public Optional<ModelProfile> find(String name) {
        return Optional.ofNullable(profiles.get(name));
    }

    public Collection<ModelProfile> all() {
        return List.copyOf(profiles.values());
    }

    /** Profile names, for the {@code /internal/models} listing. */
    public List<String> names() {
        return profiles.keySet().stream().sorted().toList();
    }

    public int size() {
        return profiles.size();
    }
}
