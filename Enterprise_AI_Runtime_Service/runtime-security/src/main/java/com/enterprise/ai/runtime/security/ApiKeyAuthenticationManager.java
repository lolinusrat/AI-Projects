package com.enterprise.ai.runtime.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Map;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.ReactiveAuthenticationManager;
import org.springframework.security.core.Authentication;
import reactor.core.publisher.Mono;

/**
 * Verifies platform API keys.
 *
 * <h2>Why configuration holds hashes, not keys</h2>
 *
 * <p>Keys are configured as SHA-256 hex digests. The service never holds a
 * usable credential at rest, so a leaked configuration file, a
 * {@code kubectl describe} of a ConfigMap or an accidentally committed
 * {@code application.yml} does not hand anyone a working key.
 *
 * <p>Lookup is by digest, which is also what makes the comparison constant-time
 * with respect to the key: a hash map lookup on the full digest reveals nothing
 * through timing about how many leading characters matched, which a naive
 * {@code String.equals} over the raw key would.
 *
 * <p>API keys are the simplest of the three supported schemes and the weakest —
 * they do not expire and cannot carry an end user. They are here for batch jobs
 * and for teams migrating onto the platform. OAuth2 is the intended production
 * scheme.
 */
public class ApiKeyAuthenticationManager implements ReactiveAuthenticationManager {

    private final Map<String, RuntimeSecurityProperties.ApiKey> byDigest;

    public ApiKeyAuthenticationManager(Map<String, RuntimeSecurityProperties.ApiKey> byDigest) {
        this.byDigest = Map.copyOf(byDigest);
    }

    @Override
    public Mono<Authentication> authenticate(Authentication authentication) {
        String presented = String.valueOf(authentication.getCredentials());
        RuntimeSecurityProperties.ApiKey key = byDigest.get(sha256(presented));

        if (key == null) {
            // One message for every failure mode. Distinguishing "unknown key" from
            // "revoked key" would confirm to an attacker that a guessed key once
            // existed, which is more than they should learn from a 401.
            return Mono.error(new BadCredentialsException("the presented API key is not valid"));
        }
        return Mono.just(new PlatformApiKeyAuthentication(key.application(), key.id(), key.scopes()));
    }

    /** Hashes a key the way configuration stores it. Also used by the key-minting docs. */
    public static String sha256(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is unavailable on this JVM", e);
        }
    }
}
