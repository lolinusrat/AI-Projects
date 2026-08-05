package com.enterprise.gateway.api.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Who may call the gateway.
 *
 * <p>The threat model is narrow and worth stating, because it drives everything
 * here. The gateway holds every vendor credential in the organisation. Anyone
 * who can call it can spend the enterprise's entire AI budget, and can do so
 * while bypassing the prompt registry, guardrails and budget enforcement that
 * the Runtime Service applies. The only intended caller is the Runtime Service,
 * and this service should not be routable from anywhere else.
 *
 * <p>Two supported shapes:
 *
 * <ul>
 *   <li><strong>JWT</strong>, when an issuer is configured. The Runtime Service
 *       presents a bearer token.
 *   <li><strong>mTLS or a service mesh</strong>, when one is not. The mesh is
 *       the authentication, and the application layer adds nothing on top of it.
 * </ul>
 *
 * <p>Which applies is decided here, in one bean, by inspecting configuration.
 * Expressing it as two conditionally-registered beans would make the outcome
 * depend on bean-definition ordering — and a security filter chain that silently
 * resolves to the wrong one of two candidates is not a failure mode worth
 * accepting for tidier annotations.
 */
@Configuration(proxyBeanMethods = false)
@EnableWebFluxSecurity
public class SecurityConfiguration {

    private static final Logger log = LoggerFactory.getLogger(SecurityConfiguration.class);

    /** Property whose presence selects JWT authentication. */
    public static final String ISSUER_PROPERTY = "spring.security.oauth2.resourceserver.jwt.issuer-uri";

    /**
     * The filter chain.
     *
     * <p>CSRF is disabled deliberately rather than by oversight: this API is
     * called by a service holding a bearer token or a client certificate, never
     * by a browser carrying an ambient cookie, so there is no cross-site request
     * to forge.
     *
     * <p>Actuator's health and info endpoints are always open, because a
     * Kubernetes kubelet cannot present a credential. Nothing else under
     * {@code /actuator} is — {@code /actuator/env} and
     * {@code /actuator/configprops} would otherwise expose the catalog,
     * including every credential reference in it.
     */
    @Bean
    public SecurityWebFilterChain gatewaySecurity(ServerHttpSecurity http, Environment environment) {
        boolean jwtConfigured = environment.getProperty(ISSUER_PROPERTY) != null;

        http.csrf(ServerHttpSecurity.CsrfSpec::disable)
                .httpBasic(ServerHttpSecurity.HttpBasicSpec::disable)
                .formLogin(ServerHttpSecurity.FormLoginSpec::disable);

        if (jwtConfigured) {
            log.info("authenticating callers with JWT bearer tokens");
            return http
                    .authorizeExchange(exchange -> exchange
                            .pathMatchers("/actuator/health/**", "/actuator/info").permitAll()
                            .anyExchange().authenticated())
                    .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> { }))
                    .build();
        }

        log.warn("no JWT issuer configured: the gateway is relying on mTLS or a service mesh for "
                + "authentication. Ensure it is not routable from outside the mesh.");
        return http
                .authorizeExchange(exchange -> exchange.anyExchange().permitAll())
                .build();
    }

    /** Refuses to start when the deployment believes it is authenticating callers and is not. */
    @Bean
    public StartupSecurityCheck startupSecurityCheck(GatewayProperties properties, Environment environment) {
        return new StartupSecurityCheck(properties, environment);
    }
}
