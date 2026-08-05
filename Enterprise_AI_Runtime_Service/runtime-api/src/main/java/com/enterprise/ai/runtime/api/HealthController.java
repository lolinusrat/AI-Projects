package com.enterprise.ai.runtime.api;

import com.enterprise.ai.runtime.common.spi.RuntimeConfigurationCache;
import com.enterprise.ai.runtime.inference.RuntimeInferenceProperties;
import com.enterprise.ai.runtime.inference.gateway.ModelGatewayClient;
import io.micrometer.prometheusmetrics.PrometheusMeterRegistry;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Liveness, readiness and metrics.
 *
 * <h2>Why liveness and readiness are different endpoints</h2>
 *
 * <p>They answer different questions and conflating them causes outages.
 *
 * <p><strong>Liveness</strong> asks "is this process healthy enough to keep
 * running". Answering no gets it killed and restarted. It must therefore depend
 * on nothing external: if it checked the Model Gateway, then a gateway outage
 * would restart every runtime instance simultaneously, adding a fleet-wide cold
 * start to an incident the restarts cannot fix.
 *
 * <p><strong>Readiness</strong> asks "should this instance receive traffic". It
 * checks the things that make a request answerable: has the control plane
 * published configuration, and is the gateway reachable. A freshly started
 * instance with an empty configuration cache is alive but useless, and routing
 * traffic to it would produce a burst of 503s during every deployment.
 */
@RestController
public class HealthController {

    private final RuntimeConfigurationCache configuration;
    private final ModelGatewayClient gateway;
    private final PrometheusMeterRegistry prometheus;
    private final Duration healthTimeout;

    public HealthController(RuntimeConfigurationCache configuration, ModelGatewayClient gateway,
                            PrometheusMeterRegistry prometheus,
                            RuntimeInferenceProperties inferenceProperties) {
        this.configuration = configuration;
        this.gateway = gateway;
        this.prometheus = prometheus;
        this.healthTimeout = inferenceProperties.getConnectTimeout();
    }

    /**
     * Liveness.
     *
     * <p>Returns 200 whenever the process can serve a request at all. Deliberately
     * dependency-free.
     */
    @GetMapping(path = "/v1/health", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<Map<String, Object>> health() {
        return Mono.just(Map.of("status", "UP"));
    }

    /**
     * Readiness.
     *
     * <p>503 until the control plane has published configuration and the gateway
     * answers. The body names which check failed, so an operator does not have to
     * guess which of the two it was.
     */
    @GetMapping(path = "/v1/ready", produces = MediaType.APPLICATION_JSON_VALUE)
    public Mono<ResponseEntity<Map<String, Object>>> ready() {
        boolean configured = configuration.isPopulated();

        return gateway.health(healthTimeout).map(gatewayHealth -> {
            Map<String, Object> body = new LinkedHashMap<>();
            Map<String, Object> checks = new LinkedHashMap<>();
            checks.put("configuration", configured ? "UP" : "DOWN");
            checks.put("configurationVersion", configuration.version());
            checks.put("modelGateway", gatewayHealth.isHealthy() ? "UP" : "DOWN");

            boolean ready = configured && gatewayHealth.isHealthy();
            body.put("status", ready ? "UP" : "DOWN");
            body.put("checks", checks);

            return ResponseEntity
                    .status(ready ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE)
                    .body(body);
        });
    }

    /**
     * The Prometheus scrape endpoint.
     *
     * <p>Authenticated, unlike the health endpoints. These metrics carry per
     * application and per use case spend, which is commercially sensitive inside a
     * large organisation — and unlike a Kubernetes probe, Prometheus can present a
     * credential.
     */
    @GetMapping(path = "/v1/metrics", produces = MediaType.TEXT_PLAIN_VALUE)
    public Mono<String> metrics() {
        return Mono.fromSupplier(prometheus::scrape);
    }
}
