package com.enterprise.ai.runtime.guardrails;

import com.enterprise.ai.runtime.common.spi.GuardrailExecutor;
import com.enterprise.ai.runtime.guardrails.local.HeuristicGuardrailExecutor;
import io.netty.channel.ChannelOption;
import java.util.concurrent.TimeUnit;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

/**
 * Wires guardrail execution.
 *
 * <p>The remote executor is used when a Guardrail Service URL is configured, and
 * the heuristic fixture otherwise. Selecting on the presence of a URL rather than
 * on an {@code enabled} flag is deliberate: it makes the production path the one
 * that follows from having the infrastructure, instead of from remembering to
 * set a second property.
 */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(RuntimeGuardrailProperties.class)
public class RuntimeGuardrailConfiguration {

    /**
     * The guardrail executor: remote when a service URL is configured, the
     * development heuristic otherwise.
     *
     * <p>One bean method rather than two conditional ones, because
     * {@code @ConditionalOnProperty} considers a property <em>present</em> when it
     * is set to an empty string — and {@code ${GUARDRAIL_SERVICE_URL:}} in a
     * container with the variable unset produces exactly that. The conditional
     * form silently wired the remote executor against an empty base URL, every
     * guardrail call failed, and the fail-closed policy then blocked all traffic:
     * a correct-looking configuration that refused every request.
     */
    @Bean
    @ConditionalOnMissingBean(GuardrailExecutor.class)
    public GuardrailExecutor guardrailExecutor(RuntimeGuardrailProperties properties,
                                               WebClient.Builder builder) {
        String url = properties.getUrl();
        if (url == null || url.isBlank()) {
            return new HeuristicGuardrailExecutor();
        }
        return remoteGuardrailExecutor(properties, builder);
    }

    private GuardrailExecutor remoteGuardrailExecutor(RuntimeGuardrailProperties properties,
                                                      WebClient.Builder builder) {
        ConnectionProvider connections = ConnectionProvider.builder("guardrails")
                .maxConnections(properties.getMaxConnections())
                .pendingAcquireTimeout(properties.getConnectTimeout())
                .build();

        HttpClient httpClient = HttpClient.create(connections)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS,
                        (int) properties.getConnectTimeout().toMillis())
                // A read timeout is applied here as a backstop; the per-request
                // ceiling that actually governs comes from the guardrail policy,
                // because how long a check may take is a policy decision.
                .responseTimeout(properties.getResponseTimeout())
                .doOnConnected(connection -> connection.addHandlerLast(
                        new io.netty.handler.timeout.ReadTimeoutHandler(
                                properties.getResponseTimeout().toMillis(), TimeUnit.MILLISECONDS)));

        return new RemoteGuardrailExecutor(builder.clone()
                .baseUrl(properties.getUrl())
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .build());
    }
}
