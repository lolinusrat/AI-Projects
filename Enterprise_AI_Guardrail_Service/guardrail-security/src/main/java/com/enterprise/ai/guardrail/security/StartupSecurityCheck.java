package com.enterprise.ai.guardrail.security;

import java.util.Arrays;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.core.env.Environment;

/**
 * Refuses to start a production deployment that is not authenticating callers.
 *
 * <h2>Why this is a startup failure and not a warning</h2>
 *
 * <p>A warning about missing authentication is logged once, at boot, into a stream
 * nobody reads until an incident. The misconfiguration it describes is invisible
 * afterwards: the service is healthy, every request succeeds, and the only
 * observable difference is that anybody who can reach the port can use it. That is
 * a defect that survives for months.
 *
 * <p>Failing to start is loud, immediate, and happens in a deploy pipeline where
 * someone is watching. The trade is a failed deployment against an unauthenticated
 * guardrail service in production, which is not a close call.
 *
 * <p>The check is deliberately narrow. It fires only when a profile named
 * {@code prod} or {@code production} is active <em>and</em> neither a JWT issuer
 * nor an explicit mesh acknowledgement is configured. A developer running locally
 * is unaffected; a deployment that genuinely terminates mTLS at a mesh sets
 * {@code guardrail.security.mesh-authenticated=true} and states that intent on the
 * record.
 */
public class StartupSecurityCheck implements InitializingBean {

    private static final Logger log = LoggerFactory.getLogger(StartupSecurityCheck.class);

    /** Set true when a service mesh authenticates callers before they reach this service. */
    public static final String MESH_PROPERTY = "guardrail.security.mesh-authenticated";

    private static final java.util.Set<String> PRODUCTION_PROFILES =
            java.util.Set.of("prod", "production");

    private final Environment environment;

    public StartupSecurityCheck(Environment environment) {
        this.environment = environment;
    }

    @Override
    public void afterPropertiesSet() {
        boolean production = Arrays.stream(environment.getActiveProfiles())
                .map(profile -> profile.toLowerCase(java.util.Locale.ROOT))
                .anyMatch(PRODUCTION_PROFILES::contains);

        if (!production) {
            return;
        }

        boolean jwtConfigured =
                environment.getProperty(GuardrailSecurityConfiguration.ISSUER_PROPERTY) != null;
        boolean meshAcknowledged = environment.getProperty(MESH_PROPERTY, Boolean.class, false);

        if (jwtConfigured || meshAcknowledged) {
            log.info("startup security check passed: callers are authenticated by {}",
                    jwtConfigured ? "JWT" : "the service mesh");
            return;
        }

        throw new IllegalStateException("""
                This deployment is running with a production profile and has no caller \
                authentication configured. The guardrail service must not be reachable by \
                anything but the Runtime Service: unrestricted access to it is an evasion \
                oracle for every detector, and lets an unauthenticated caller write to the \
                audit trail.

                Configure one of:
                  - %s, to authenticate callers with JWT bearer tokens; or
                  - %s=true, if a service mesh terminates mTLS in front of this service.
                """.formatted(GuardrailSecurityConfiguration.ISSUER_PROPERTY, MESH_PROPERTY));
    }
}
