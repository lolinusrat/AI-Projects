package com.enterprise.gateway.auth;

import com.enterprise.gateway.common.error.AuthenticationException;
import java.util.Map;
import java.util.Objects;
import reactor.core.publisher.Mono;

/**
 * Dereferences a secret pointer such as {@code env:OPENAI_API_KEY}.
 *
 * <p>Separate from {@link CredentialProvider} so that "which authentication
 * scheme" and "where the secret lives" vary independently. An organisation that
 * moves from environment variables to Vault changes one bean and keeps every
 * credential provider, and vice versa.
 */
public interface SecretResolver {

    /** The scheme this resolver handles, without the colon — {@code env}, {@code vault}, {@code aws-sm}. */
    String scheme();

    /**
     * Resolves the part of the reference after the scheme.
     *
     * @param path the reference minus {@code scheme:}
     * @return the secret value; the Mono errors if it cannot be resolved
     */
    Mono<String> resolve(String path);

    /**
     * Reads secrets from the process environment, and from a supplied map for tests.
     *
     * <p>The default in every deployment, because the only sane way to hand a
     * container a secret is through its environment or a mounted file, and both
     * arrive here as {@code env:} references. Anything richer — rotation,
     * leasing, audit — is a different resolver.
     */
    class EnvironmentSecretResolver implements SecretResolver {

        private final Map<String, String> overrides;

        public EnvironmentSecretResolver() {
            this(Map.of());
        }

        public EnvironmentSecretResolver(Map<String, String> overrides) {
            this.overrides = Map.copyOf(Objects.requireNonNull(overrides));
        }

        @Override
        public String scheme() {
            return "env";
        }

        @Override
        public Mono<String> resolve(String path) {
            return Mono.fromCallable(() -> {
                String value = overrides.get(path);
                if (value == null) {
                    value = System.getenv(path);
                }
                if (value == null || value.isBlank()) {
                    // Names the variable, never a value: this message reaches logs.
                    throw new AuthenticationException("secret-store",
                            "environment variable '" + path + "' is not set");
                }
                return value;
            });
        }
    }
}
