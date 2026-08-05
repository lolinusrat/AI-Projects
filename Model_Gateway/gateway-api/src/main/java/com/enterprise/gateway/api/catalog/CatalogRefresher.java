package com.enterprise.gateway.api.catalog;

import com.enterprise.gateway.api.config.GatewayProperties;
import com.enterprise.gateway.provider.ProviderRegistry;
import com.enterprise.gateway.routing.ModelCatalog;
import com.enterprise.gateway.token.PriceCatalog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * Applies catalog snapshots to the live registries.
 *
 * <p>Loads once at startup and then on a schedule. The refresh is what makes
 * onboarding a provider, repointing a profile or disabling a misbehaving
 * deployment a configuration change rather than a release — the running gateway
 * picks it up on the next cycle with no restart and no dropped requests.
 *
 * <p>A failed refresh keeps the previous catalog. That is the important
 * property: a control plane outage, a malformed publication or a network blip
 * must never take away routes the gateway is currently serving traffic with. A
 * stale catalog is a far better failure than an empty one.
 */
public class CatalogRefresher {

    private static final Logger log = LoggerFactory.getLogger(CatalogRefresher.class);

    private final CatalogSource source;
    private final ProviderRegistry registry;
    private final ModelCatalog modelCatalog;
    private final PriceCatalog priceCatalog;

    public CatalogRefresher(CatalogSource source,
                            ProviderRegistry registry,
                            ModelCatalog modelCatalog,
                            PriceCatalog priceCatalog) {
        this.source = source;
        this.registry = registry;
        this.modelCatalog = modelCatalog;
        this.priceCatalog = priceCatalog;
    }

    /**
     * Loads the catalog once the context is up.
     *
     * <p>On {@link ApplicationReadyEvent} rather than in a constructor so that a
     * slow or failing catalog source cannot prevent the context from starting —
     * a gateway that is up and reporting an empty catalog is diagnosable, while
     * one that failed to start is a pod crash-looping with a stack trace.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void loadOnStartup() {
        boolean loaded = refresh();
        if (!loaded || registry.deployments().isEmpty()) {
            log.warn("the gateway started with no usable catalog: every request will fail with "
                    + "model_not_found until a catalog is published");
        }
    }

    /** Re-reads the catalog on the configured interval. */
    @Scheduled(fixedDelayString = "${gateway.health.catalog-interval:300s}")
    public void refreshOnSchedule() {
        refresh();
    }

    /**
     * Applies one snapshot.
     *
     * <p>Deployments first, then profiles: a profile whose deployment has not
     * been registered yet resolves to nothing, so applying them in the other
     * order would leave a window in which live requests see a broken catalog.
     *
     * @return whether the refresh succeeded
     */
    public boolean refresh() {
        try {
            CatalogSource.Snapshot snapshot = source.load();
            if (snapshot.isEmpty()) {
                log.warn("catalog source returned nothing; keeping the previous catalog");
                return false;
            }
            registry.replaceAll(snapshot.deployments());
            modelCatalog.replaceAll(snapshot.profiles());
            priceCatalog.replaceAll(snapshot.prices());
            return true;
        } catch (RuntimeException e) {
            log.error("catalog refresh failed; continuing with the previous catalog", e);
            return false;
        }
    }
}
