package com.enterprise.gateway.auth;

import java.util.Map;
import java.util.Objects;
import org.springframework.lang.Nullable;

/**
 * How to obtain the credential for a deployment — never the credential itself.
 *
 * <p>{@code ref} is a pointer into a secret store ({@code env:OPENAI_API_KEY},
 * {@code vault:secret/ai/openai#key}, {@code aws-sm:prod/openai}), resolved at
 * request time by a {@link SecretResolver}. Catalog configuration therefore
 * carries no secret material, which is what makes it safe to publish from the
 * control plane, store in git and print in a support ticket.
 *
 * @param type       selects the {@link CredentialProvider}: {@code api-key}, {@code oauth2},
 *                   {@code aws-iam}, {@code azure-identity}, {@code none}
 * @param ref        pointer into a secret store, interpreted by the resolver
 * @param headerName header to place an API key in, when {@code type} is {@code api-key}
 * @param sslBundle  Spring SSL bundle providing the client certificate for mTLS, if any
 * @param properties provider-specific settings — OAuth token URL, scope, AWS region
 */
public record CredentialDescriptor(
        String type,
        @Nullable String ref,
        @Nullable String headerName,
        @Nullable String sslBundle,
        Map<String, String> properties) {

    /** Type identifier for deployments that need no application-layer credential. */
    public static final String TYPE_NONE = "none";

    public static final CredentialDescriptor NONE =
            new CredentialDescriptor(TYPE_NONE, null, null, null, Map.of());

    public CredentialDescriptor {
        Objects.requireNonNull(type, "credential type must not be null");
        properties = properties == null ? Map.of() : Map.copyOf(properties);
    }

    public static CredentialDescriptor apiKey(String ref, String headerName) {
        return new CredentialDescriptor("api-key", ref, headerName, null, Map.of());
    }

    public String property(String key, String defaultValue) {
        return properties.getOrDefault(key, defaultValue);
    }

    @Nullable
    public String property(String key) {
        return properties.get(key);
    }

    /** Whether mTLS is configured, which composes with any {@code type}. */
    public boolean hasMutualTls() {
        return sslBundle != null && !sslBundle.isBlank();
    }
}
