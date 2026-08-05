package com.enterprise.gateway.routing;

import com.enterprise.gateway.capabilities.CapabilityResolver;
import com.enterprise.gateway.capabilities.ModelCapabilities;
import com.enterprise.gateway.common.error.ModelNotFoundException;
import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.provider.ProviderRegistry;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import com.enterprise.gateway.provider.spi.ModelProvider;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Turns a logical model profile into concrete, usable candidates.
 *
 * <p>Resolution walks {@code profile → route → deployment → adapter} and drops
 * any candidate that cannot actually serve <em>this</em> request. What it drops,
 * and in what order, is the design:
 *
 * <ol>
 *   <li><strong>Disabled or unregistered deployments.</strong> A catalog can
 *       reference a deployment this build has no adapter for.
 *   <li><strong>Region violations</strong>, when the policy pins them. Dropped
 *       before health, because a data-residency rule is not something a healthy
 *       alternative should be allowed to override.
 *   <li><strong>Incapable models.</strong> Dropped before health for a different
 *       reason: a model that cannot see images will not become able to when the
 *       first choice goes down, so keeping it as a failover candidate only
 *       converts a clear rejection into a confusing one.
 * </ol>
 *
 * <p>Health is deliberately <em>not</em> filtered here. Resolution answers
 * "which deployments could serve this?", and the router then answers "in what
 * order should we try them?". Merging the two would make a capability error and
 * an outage indistinguishable to the caller.
 */
public class ModelResolver {

    private static final Logger log = LoggerFactory.getLogger(ModelResolver.class);

    private final ModelCatalog catalog;
    private final ProviderRegistry registry;
    private final CapabilityResolver capabilityResolver;

    public ModelResolver(ModelCatalog catalog, ProviderRegistry registry, CapabilityResolver capabilityResolver) {
        this.catalog = Objects.requireNonNull(catalog, "catalog must not be null");
        this.registry = Objects.requireNonNull(registry, "registry must not be null");
        this.capabilityResolver = Objects.requireNonNull(capabilityResolver, "capabilityResolver must not be null");
    }

    /**
     * Resolves every candidate that could serve a request, in catalog order.
     *
     * @throws ModelNotFoundException if the profile is unknown, or if nothing survives filtering.
     *         The message distinguishes the two, because "no such profile" and "no deployment of
     *         this profile in your region supports vision" send an operator to different places.
     */
    public List<ResolvedTarget> resolve(InferenceRequest request) {
        ModelProfile profile = catalog.find(request.modelProfile())
                .orElseThrow(() -> ModelNotFoundException.unknownProfile(request.modelProfile()));

        String requiredRegion = profile.policy().pinRegion() ? request.attribution().region() : null;

        List<ResolvedTarget> candidates = new ArrayList<>();
        List<String> rejections = new ArrayList<>();

        for (ModelRoute route : profile.routes()) {
            Optional<ProviderDeployment> maybeDeployment = registry.deployment(route.deploymentId());
            if (maybeDeployment.isEmpty()) {
                rejections.add(route.deploymentId() + ": not registered");
                continue;
            }
            ProviderDeployment deployment = maybeDeployment.get();

            if (!deployment.enabled()) {
                rejections.add(deployment.qualifiedId() + ": administratively disabled");
                continue;
            }
            if (requiredRegion != null && !requiredRegion.equals(deployment.region())) {
                rejections.add(deployment.qualifiedId() + ": in region " + deployment.region()
                        + ", request pinned to " + requiredRegion);
                continue;
            }

            Optional<ModelProvider> maybeProvider = registry.provider(deployment.providerId());
            if (maybeProvider.isEmpty()) {
                rejections.add(deployment.qualifiedId() + ": no adapter for provider");
                continue;
            }
            ModelProvider provider = maybeProvider.get();

            // What the model claims, narrowed to what this adapter has actually
            // implemented. A vendor feature the adapter has not mapped is, from
            // here, indistinguishable from a feature the model does not have.
            ModelCapabilities usable = provider.capabilities().intersect(route.capabilities());

            if (!capabilityResolver.canServe(request, usable)) {
                rejections.add(deployment.qualifiedId() + ": missing "
                        + usable.missing(capabilityResolver.requiredFor(request)));
                continue;
            }

            candidates.add(new ResolvedTarget(profile.name(), provider, deployment, route.providerModel(),
                    usable, route.priority(), route.weight()));
        }

        if (candidates.isEmpty()) {
            log.warn("profile '{}' resolved to no usable route; rejections: {}", profile.name(), rejections);
            throw new ModelNotFoundException(profile.name(),
                    "no deployment can serve this request (" + String.join("; ", rejections) + ")");
        }
        return candidates;
    }

    /** The policy attached to a profile, needed by the router and the failover executor. */
    public RoutingPolicy policyFor(String modelProfile) {
        return catalog.find(modelProfile).map(ModelProfile::policy).orElse(RoutingPolicy.DEFAULT);
    }

    /** Resolves an embedding profile to its candidates. */
    public List<ResolvedTarget> resolveEmbedding(String modelProfile, String region) {
        ModelProfile profile = catalog.find(modelProfile)
                .orElseThrow(() -> ModelNotFoundException.unknownProfile(modelProfile));

        List<ResolvedTarget> candidates = new ArrayList<>();
        for (ModelRoute route : profile.routes()) {
            Optional<ProviderDeployment> deployment = registry.deployment(route.deploymentId())
                    .filter(ProviderDeployment::enabled)
                    .filter(d -> !profile.policy().pinRegion() || region == null || region.equals(d.region()));
            if (deployment.isEmpty()) {
                continue;
            }
            Optional<ModelProvider> provider = registry.provider(deployment.get().providerId());
            if (provider.isEmpty()) {
                continue;
            }
            ModelCapabilities usable = provider.get().capabilities().intersect(route.capabilities());
            if (!usable.supports(com.enterprise.gateway.capabilities.Capability.EMBEDDINGS)) {
                continue;
            }
            candidates.add(new ResolvedTarget(profile.name(), provider.get(), deployment.get(),
                    route.providerModel(), usable, route.priority(), route.weight()));
        }

        if (candidates.isEmpty()) {
            throw new ModelNotFoundException(modelProfile, "no enabled deployment of this profile does embeddings");
        }
        return candidates;
    }
}
