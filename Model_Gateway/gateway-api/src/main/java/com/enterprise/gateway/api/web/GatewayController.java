package com.enterprise.gateway.api.web;

import com.enterprise.gateway.api.service.ModelGatewayService;
import com.enterprise.gateway.capabilities.Capability;
import com.enterprise.gateway.common.model.ProviderHealth;
import com.enterprise.gateway.health.ProviderHealthMonitor;
import com.enterprise.gateway.provider.ProviderRegistry;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import com.enterprise.gateway.provider.spi.ModelProvider;
import com.enterprise.gateway.routing.ModelCatalog;
import com.enterprise.gateway.routing.ModelProfile;
import com.enterprise.gateway.routing.ModelRoute;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * The gateway's entire public surface: seven endpoints, all provider-neutral.
 *
 * <p>Under {@code /internal} because the only intended caller is the Enterprise
 * AI Runtime Service. Nothing here is routed from outside the mesh, and nothing
 * here exposes a vendor concept — there is no endpoint that names a provider,
 * no field that accepts a vendor model name, and no path that proxies a vendor
 * API. That absence is the design. A gateway offering an "escape hatch" to the
 * underlying provider would have every one of its guarantees routed around
 * within a quarter.
 */
@RestController
@RequestMapping(GatewayProtocol.BASE_PATH)
public class GatewayController {

    private final ModelGatewayService gateway;
    private final ModelCatalog modelCatalog;
    private final ProviderRegistry registry;
    private final ProviderHealthMonitor healthMonitor;

    public GatewayController(ModelGatewayService gateway,
                             ModelCatalog modelCatalog,
                             ProviderRegistry registry,
                             ProviderHealthMonitor healthMonitor) {
        this.gateway = gateway;
        this.modelCatalog = modelCatalog;
        this.registry = registry;
        this.healthMonitor = healthMonitor;
    }

    /** Blocking completion. */
    @PostMapping(value = "/chat", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<GatewayProtocol.ChatResult> chat(@Valid @RequestBody GatewayProtocol.ChatPayload payload) {
        return gateway.chat(payload.toDomain(false)).map(GatewayProtocol.ChatResult::fromDomain);
    }

    /**
     * Streamed completion, as server-sent events.
     *
     * <p>Returns a {@code Flux} rather than a collected body, so back-pressure
     * reaches all the way from the caller's socket to the provider's. Buffering
     * the generation here to return it whole would defeat the entire point and
     * would hold every in-flight response in heap.
     */
    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<GatewayProtocol.StreamEvent> stream(@Valid @RequestBody GatewayProtocol.ChatPayload payload) {
        return gateway.stream(payload.toDomain(true)).map(GatewayProtocol.StreamEvent::fromDomain);
    }

    /** Embeddings. */
    @PostMapping(value = "/embeddings", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<GatewayProtocol.EmbeddingResult> embeddings(
            @Valid @RequestBody GatewayProtocol.EmbeddingPayload payload) {
        return gateway.embeddings(payload.toDomain()).map(GatewayProtocol.EmbeddingResult::fromDomain);
    }

    /** Tool selection. */
    @PostMapping(value = "/tools", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<GatewayProtocol.ToolResult> tools(@Valid @RequestBody GatewayProtocol.ToolPayload payload) {
        return gateway.tools(payload.toDomain()).map(GatewayProtocol.ToolResult::fromDomain);
    }

    /**
     * The model profiles this gateway can serve.
     *
     * <p>Reports the logical profiles and their <em>aggregate</em> capabilities,
     * never the vendor model names behind them. A Runtime Service that could
     * read the concrete models would eventually pin one, and the indirection
     * would be gone.
     *
     * <p>Capabilities are the union across routes, and the context window is the
     * minimum. Union for capabilities because a request needing vision can be
     * served as long as <em>some</em> route has it; minimum for the window
     * because a prompt only fits if it fits wherever failover might send it.
     */
    @GetMapping(value = "/models", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<List<GatewayProtocol.ModelDescriptor>> models() {
        List<GatewayProtocol.ModelDescriptor> descriptors = new ArrayList<>();

        for (ModelProfile profile : modelCatalog.all()) {
            java.util.EnumSet<Capability> union = java.util.EnumSet.noneOf(Capability.class);
            int minContext = Integer.MAX_VALUE;
            int minOutput = Integer.MAX_VALUE;
            boolean available = false;

            for (ModelRoute route : profile.routes()) {
                var deployment = registry.deployment(route.deploymentId());
                var provider = deployment.flatMap(d -> registry.provider(d.providerId()));
                if (deployment.isEmpty() || provider.isEmpty() || !deployment.get().enabled()) {
                    continue;
                }
                var usable = provider.get().capabilities().intersect(route.capabilities());
                union.addAll(usable.capabilities());
                minContext = Math.min(minContext, usable.contextWindow());
                minOutput = Math.min(minOutput, usable.maxOutputTokens());
                available |= healthMonitor.healthOf(deployment.get().providerId(),
                        deployment.get().deploymentId()).routable();
            }

            descriptors.add(new GatewayProtocol.ModelDescriptor(
                    profile.name(),
                    profile.description(),
                    union.stream().map(Capability::wireName).sorted().toList(),
                    minContext == Integer.MAX_VALUE ? 0 : minContext,
                    minOutput == Integer.MAX_VALUE ? 0 : minOutput,
                    profile.routes().size(),
                    available));
        }
        return Mono.just(descriptors);
    }

    /**
     * The providers and deployments this gateway is configured with.
     *
     * <p>An operations endpoint, not a routing one. It exists so an operator can
     * answer "is the Anthropic deployment in ap-southeast-2 taking traffic right
     * now" without reading logs. The Runtime Service has no reason to call it,
     * and no way to act on the answer.
     */
    @GetMapping(value = "/providers", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<List<GatewayProtocol.ProviderDescriptor>> providers() {
        List<GatewayProtocol.ProviderDescriptor> descriptors = new ArrayList<>();

        for (ModelProvider provider : registry.providers()) {
            List<GatewayProtocol.DeploymentDescriptor> deployments = registry.deployments().stream()
                    .filter(d -> d.providerId().equals(provider.providerId()))
                    .map(this::describe)
                    .toList();

            descriptors.add(new GatewayProtocol.ProviderDescriptor(
                    provider.providerId(),
                    provider.capabilities().wireProtocol(),
                    provider.capabilities().supported().stream().map(Capability::wireName).sorted().toList(),
                    deployments));
        }
        return Mono.just(descriptors);
    }

    /**
     * Whether the gateway can serve traffic.
     *
     * <p>Reports {@code degraded} rather than failing when some deployments are
     * offline, and {@code down} only when none can be reached. A gateway with
     * two of three providers healthy is doing exactly what it was built for, and
     * a load balancer must not remove it for that.
     */
    @GetMapping(value = "/health", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<GatewayProtocol.HealthResult> health() {
        List<ProviderDeployment> enabled = registry.deployments().stream()
                .filter(ProviderDeployment::enabled)
                .toList();

        List<GatewayProtocol.DeploymentDescriptor> unhealthy = enabled.stream()
                .filter(d -> !healthMonitor.healthOf(d.providerId(), d.deploymentId()).routable())
                .map(this::describe)
                .toList();

        String status;
        if (enabled.isEmpty()) {
            status = "down";
        } else if (unhealthy.size() == enabled.size()) {
            status = "down";
        } else if (unhealthy.isEmpty()) {
            status = "up";
        } else {
            status = "degraded";
        }

        return Mono.just(new GatewayProtocol.HealthResult(status,
                registry.activeProviders().size(), enabled.size(), modelCatalog.size(), unhealthy));
    }

    private GatewayProtocol.DeploymentDescriptor describe(ProviderDeployment deployment) {
        ProviderHealth health = healthMonitor.healthOf(deployment.providerId(), deployment.deploymentId());
        return new GatewayProtocol.DeploymentDescriptor(
                deployment.deploymentId(),
                deployment.region(),
                deployment.enabled(),
                health.state().name(),
                health.circuitState().name(),
                health.successRate(),
                health.averageLatency().toMillis());
    }
}
