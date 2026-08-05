package com.enterprise.gateway.auth;

import com.enterprise.gateway.common.error.AuthenticationException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import reactor.core.publisher.Mono;

/**
 * Routes a secret reference to the {@link SecretResolver} for its scheme.
 *
 * <p>A reference is {@code scheme:path}. A reference with no scheme is treated
 * as a literal value — supported only so a developer can run the gateway
 * against a personal key without standing up a secret store, and logged at warn
 * so it cannot quietly reach production.
 */
public class SecretStore {

    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(SecretStore.class);

    private final Map<String, SecretResolver> resolvers = new LinkedHashMap<>();

    public SecretStore(List<SecretResolver> resolvers) {
        for (SecretResolver resolver : resolvers) {
            this.resolvers.put(resolver.scheme(), resolver);
        }
    }

    /**
     * Resolves a reference to its secret value.
     *
     * @param ref the reference, e.g. {@code env:OPENAI_API_KEY}
     * @return the secret; the Mono errors if the scheme is unknown or the value is absent
     */
    public Mono<String> resolve(String ref) {
        if (ref == null || ref.isBlank()) {
            return Mono.error(new AuthenticationException("secret-store", "no credential reference configured"));
        }
        int colon = ref.indexOf(':');
        if (colon < 0) {
            log.warn("credential reference has no scheme and is being treated as a literal value; "
                    + "use env: or a secret store outside development");
            return Mono.just(ref);
        }
        String scheme = ref.substring(0, colon);
        String path = ref.substring(colon + 1);

        SecretResolver resolver = resolvers.get(scheme);
        if (resolver == null) {
            return Mono.error(new AuthenticationException("secret-store",
                    "no resolver registered for secret scheme '" + scheme + "'; known schemes are "
                            + resolvers.keySet()));
        }
        return resolver.resolve(path);
    }

    /** The schemes this store can dereference, for the operations endpoint. */
    public java.util.Set<String> schemes() {
        return java.util.Set.copyOf(resolvers.keySet());
    }
}
