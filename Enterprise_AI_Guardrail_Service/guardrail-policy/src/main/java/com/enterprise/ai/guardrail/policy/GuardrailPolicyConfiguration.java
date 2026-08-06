package com.enterprise.ai.guardrail.policy;

import io.netty.channel.ChannelOption;
import java.time.Clock;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

/** Wires policy resolution. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(GuardrailPolicyProperties.class)
public class GuardrailPolicyConfiguration {

    @Bean
    @ConditionalOnMissingBean
    public GuardrailPolicyCompiler guardrailPolicyCompiler() {
        return new GuardrailPolicyCompiler();
    }

    /**
     * The Control Plane client: HTTP when a URL is configured, local profiles otherwise.
     *
     * <p>One bean method rather than two conditional ones, because
     * {@code @ConditionalOnProperty} treats a property set to an empty string as
     * <em>present</em> — and {@code ${CONTROL_PLANE_URL:}} in a container with the
     * variable unset produces exactly that. The conditional form would wire the
     * HTTP client against an empty base URL, every policy fetch would fail, and a
     * fail-closed profile would then block all traffic: a configuration that looks
     * correct and refuses every request. The Runtime Service hit this exact
     * failure wiring its own guardrail executor, and this is the same fix.
     */
    @Bean
    @ConditionalOnMissingBean(ControlPlaneClient.class)
    public ControlPlaneClient controlPlaneClient(GuardrailPolicyProperties properties,
                                                 WebClient.Builder builder) {
        if (!properties.hasControlPlane()) {
            return new StaticControlPlaneClient(properties.getProfiles());
        }
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS,
                        (int) properties.getConnectTimeout().toMillis())
                .responseTimeout(properties.getRequestTimeout());

        return new HttpControlPlaneClient(
                builder.clone()
                        .baseUrl(properties.getUrl())
                        .clientConnector(new ReactorClientHttpConnector(httpClient))
                        .build(),
                properties.getRequestTimeout(),
                properties.getMaxAttempts());
    }

    @Bean
    @ConditionalOnMissingBean
    public GuardrailPolicyResolver guardrailPolicyResolver(ControlPlaneClient controlPlaneClient,
                                                           GuardrailPolicyCompiler compiler,
                                                           GuardrailPolicyProperties properties,
                                                           Clock clock) {
        return new CachingGuardrailPolicyResolver(controlPlaneClient, compiler,
                properties.getRefreshAfter(), properties.getStaleCeiling(),
                properties.getNegativeTtl(), clock);
    }

    @Bean
    @ConditionalOnMissingBean
    public Clock guardrailClock() {
        return Clock.systemUTC();
    }
}
