package com.enterprise.ai.runtime.inference;

import com.enterprise.ai.runtime.common.exception.InferenceException;
import com.enterprise.ai.runtime.common.spi.InferenceExecutor;
import com.enterprise.ai.runtime.inference.gateway.GatewayMapper;
import com.enterprise.ai.runtime.inference.gateway.ModelGatewayClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import io.netty.channel.ChannelOption;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

/** Wires the Model Gateway client and inference execution. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(RuntimeInferenceProperties.class)
public class RuntimeInferenceConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public GatewayMapper gatewayMapper() {
        return new GatewayMapper();
    }

    /**
     * The HTTP client for the gateway.
     *
     * <p>No {@code responseTimeout} is set on the connector. Doing so would apply
     * it to the streaming endpoint too, severing healthy streams that pause
     * between tokens. The blocking path applies its own ceiling per request, from
     * the routing policy, which is where a per-use-case timeout belongs anyway.
     */
    @Bean
    @ConditionalOnMissingBean
    public ModelGatewayClient modelGatewayClient(RuntimeInferenceProperties properties,
                                                 WebClient.Builder builder,
                                                 ObjectMapper objectMapper) {
        ConnectionProvider connections = ConnectionProvider.builder("model-gateway")
                .maxConnections(properties.getMaxConnections())
                .pendingAcquireTimeout(properties.getConnectTimeout())
                .build();

        HttpClient httpClient = HttpClient.create(connections)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS,
                        (int) properties.getConnectTimeout().toMillis());

        return new ModelGatewayClient(builder.clone()
                .baseUrl(properties.getGatewayUrl())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                // Model responses are large and streaming buffers are not; the
                // default 256 KB limit truncates long completions.
                .codecs(codecs -> codecs.defaultCodecs().maxInMemorySize(8 * 1024 * 1024))
                .build(), objectMapper);
    }

    /**
     * The breaker registry.
     *
     * <p>The failure predicate excludes non-retryable inference failures. A
     * provider refusing a request on content grounds says nothing about the
     * gateway's health, and counting it would open the breaker for traffic that
     * is working perfectly well.
     */
    @Bean
    @ConditionalOnMissingBean
    public CircuitBreakerRegistry circuitBreakerRegistry(RuntimeInferenceProperties properties) {
        return CircuitBreakerRegistry.of(CircuitBreakerConfig.custom()
                .failureRateThreshold(properties.getFailureRateThreshold())
                .waitDurationInOpenState(properties.getBreakerWaitDuration())
                .slidingWindowSize(properties.getBreakerSlidingWindowSize())
                .permittedNumberOfCallsInHalfOpenState(3)
                .recordException(failure ->
                        !(failure instanceof InferenceException inference) || inference.retryable())
                .build());
    }

    @Bean
    @ConditionalOnMissingBean
    public InferenceExecutor inferenceExecutor(ModelGatewayClient gateway, GatewayMapper mapper,
                                               CircuitBreakerRegistry breakers,
                                               RuntimeInferenceProperties properties) {
        return new DefaultInferenceExecutor(gateway, mapper, breakers, properties);
    }
}
