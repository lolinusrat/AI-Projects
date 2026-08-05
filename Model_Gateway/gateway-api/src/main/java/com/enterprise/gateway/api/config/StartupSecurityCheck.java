package com.enterprise.gateway.api.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.env.Environment;

/**
 * Refuses to start an unauthenticated gateway that believes it is authenticated.
 *
 * <p>The failure this exists to prevent is specific and quiet: a deployment sets
 * {@code gateway.require-auth: true}, an operator assumes callers are being
 * authenticated, and no JWT issuer was ever configured — so every caller on the
 * network can spend the organisation's AI budget while bypassing every control
 * the Runtime Service enforces. Nothing about that is visible in a log line or
 * a dashboard.
 *
 * <p>Failing at startup makes the misconfiguration impossible to miss and
 * impossible to run with. Running without application-layer authentication
 * stays entirely supported — a mesh doing mTLS is a normal deployment — but it
 * has to be stated, by setting {@code gateway.require-auth: false}.
 */
public class StartupSecurityCheck {

    private static final Logger log = LoggerFactory.getLogger(StartupSecurityCheck.class);

    private static final String ISSUER_PROPERTY = "spring.security.oauth2.resourceserver.jwt.issuer-uri";

    private final GatewayProperties properties;
    private final Environment environment;

    public StartupSecurityCheck(GatewayProperties properties, Environment environment) {
        this.properties = properties;
        this.environment = environment;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void verify() {
        boolean issuerConfigured = environment.getProperty(ISSUER_PROPERTY) != null;

        if (properties.requireAuth() && !issuerConfigured) {
            throw new IllegalStateException("""
                    gateway.require-auth is true but no JWT issuer is configured, so every endpoint \
                    is open at the application layer. This gateway holds every vendor credential in \
                    the organisation and callers can bypass prompt, guardrail and budget controls. \
                    Either set %s, or set gateway.require-auth=false to declare that mTLS or a \
                    service mesh is the boundary.""".formatted(ISSUER_PROPERTY));
        }
        if (!issuerConfigured) {
            log.warn("no JWT issuer configured: the gateway is relying on mTLS or a service mesh "
                    + "for authentication. Ensure it is not routable from outside the mesh.");
        }
    }
}
