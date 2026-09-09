package com.enterprise.ai.guardrail.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Who may call this service.
 *
 * <h2>The threat model, because it drives everything below</h2>
 *
 * <p>Anyone who can call this service can ask it to evaluate arbitrary text — which
 * is, on its face, harmless. It is not, for three reasons:
 *
 * <ul>
 *   <li><strong>It is an oracle.</strong> Unlimited access to a detector is
 *       unlimited free feedback on how to evade it. An attacker who can submit
 *       10,000 variants and see which ones score highly does not need to guess at
 *       the patterns; they can derive a bypass empirically, then use it against
 *       the production assistant.
 *   <li><strong>It writes to the audit trail.</strong> An unauthenticated caller
 *       can flood the evidence store with fabricated evaluations, which both costs
 *       money and pollutes the record that compliance reporting is built on.
 *   <li><strong>It is a policy disclosure.</strong> The capabilities endpoint and
 *       the evidence reasons together describe what the enterprise checks for.
 * </ul>
 *
 * <p>The only intended caller is the Runtime Service, and this service should not
 * be routable from anywhere else. Two supported shapes:
 *
 * <ul>
 *   <li><strong>JWT</strong>, when an issuer is configured. The Runtime Service
 *       presents a bearer token.
 *   <li><strong>mTLS or a service mesh</strong>, when one is not. The mesh is the
 *       authentication and the application layer adds nothing on top of it.
 * </ul>
 *
 * <p>Which applies is decided here, in one bean, by inspecting configuration.
 * Expressing it as two conditionally-registered beans would make the outcome
 * depend on bean-definition ordering, and a security filter chain that silently
 * resolves to the wrong one of two candidates is not a failure mode worth
 * accepting for tidier annotations. The Model Gateway makes the same call for the
 * same reason.
 */
@Configuration(proxyBeanMethods = false)
@EnableWebFluxSecurity
public class GuardrailSecurityConfiguration {

    private static final Logger log = LoggerFactory.getLogger(GuardrailSecurityConfiguration.class);

    /** Property whose presence selects JWT authentication. */
    public static final String ISSUER_PROPERTY = "spring.security.oauth2.resourceserver.jwt.issuer-uri";

    /**
     * The filter chain.
     *
     * <p>CSRF is disabled deliberately rather than by oversight: this API is called
     * by a service holding a bearer token or a client certificate, never by a
     * browser carrying an ambient cookie, so there is no cross-site request to
     * forge.
     *
     * <p>Health and info are open, because a kubelet cannot present a credential.
     * Nothing else under {@code /actuator} is — {@code /actuator/env} and
     * {@code /actuator/configprops} would otherwise expose the Control Plane URL,
     * the evidence fingerprint key reference and the full detector configuration.
     */
    @Bean
    public SecurityWebFilterChain guardrailSecurity(ServerHttpSecurity http, Environment environment) {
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

        log.warn("no JWT issuer configured: the guardrail service is relying on mTLS or a service "
                + "mesh for authentication. Ensure it is not routable from outside the mesh — an "
                + "open guardrail endpoint is a free evasion oracle.");
        return http
                .authorizeExchange(exchange -> exchange.anyExchange().permitAll())
                .build();
    }

    /** Refuses to start when the deployment believes it is authenticating callers and is not. */
    @Bean
    public StartupSecurityCheck startupSecurityCheck(Environment environment) {
        return new StartupSecurityCheck(environment);
    }
}
