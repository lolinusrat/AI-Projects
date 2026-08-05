package com.enterprise.gateway.api.service;

import com.enterprise.gateway.api.config.GatewayProperties;
import com.enterprise.gateway.health.ProviderHealthMonitor;
import com.enterprise.gateway.provider.ProviderRegistry;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import reactor.core.publisher.Flux;

/**
 * Actively probes deployments that live traffic is not currently exercising.
 *
 * <p>Observed traffic is the better health signal and is what the monitor
 * normally uses. Probing fills the one gap that leaves: a deployment with no
 * traffic has no observations, so it reads as healthy and the first real
 * request after an outage begins is the one that discovers it. On a failover
 * target — which by definition sees no traffic until it is needed — that is
 * precisely the wrong moment to find out.
 *
 * <p>Probes are cheap by design. Adapters implement them as a model listing or
 * a tags call, never as a model invocation, so this costs nothing per cycle.
 *
 * <p>A probe result only ever <em>opens</em> a circuit. It never closes one: a
 * successful listing says the endpoint is reachable, not that it can serve a
 * generation, and letting that reopen a breaker would undo a decision made on
 * the stronger evidence of real failed requests.
 */
public class ProviderHealthProbe {

    private static final Logger log = LoggerFactory.getLogger(ProviderHealthProbe.class);

    private final ProviderRegistry registry;
    private final ProviderHealthMonitor monitor;
    private final GatewayProperties properties;

    public ProviderHealthProbe(ProviderRegistry registry,
                               ProviderHealthMonitor monitor,
                               GatewayProperties properties) {
        this.registry = registry;
        this.monitor = monitor;
        this.properties = properties;
    }

    /** Probes every enabled deployment. */
    @Scheduled(fixedDelayString = "${gateway.health.probe-interval:60s}")
    public void probeAll() {
        if (!properties.health().probeEnabled()) {
            return;
        }
        Flux.fromIterable(registry.deployments())
                .filter(ProviderDeployment::enabled)
                .flatMap(deployment -> registry.provider(deployment.providerId())
                        .map(provider -> provider.probe(deployment))
                        .orElse(reactor.core.publisher.Mono.empty())
                        // A probe failure is information, not an error to propagate.
                        // One unreachable deployment must not abort the whole sweep.
                        .onErrorResume(error -> {
                            log.debug("probe of {} failed: {}", deployment.qualifiedId(), error.toString());
                            return reactor.core.publisher.Mono.empty();
                        }))
                .doOnNext(monitor::recordProbe)
                .subscribe();
    }
}
