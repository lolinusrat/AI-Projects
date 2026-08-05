package com.enterprise.ai.runtime.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * How callers authenticate to the platform.
 *
 * <p>mTLS is deliberately absent from this enumeration. Client certificates are
 * configured on the server's SSL bundle one layer down and <em>compose</em> with
 * any of these schemes rather than replacing them: a deployment can require a
 * client certificate at the transport layer and an OAuth2 token at the
 * application layer, and usually should.
 */
@ConfigurationProperties(prefix = "runtime.security")
public class RuntimeSecurityProperties {

    /** The application-layer authentication scheme. */
    public enum Mode {

        /**
         * No authentication.
         *
         * <p>Only defensible when something in front of the service — a mesh, a
         * gateway, mTLS — has already established identity. The service logs a
         * warning at startup so this is never in force by accident.
         */
        NONE,

        /** Static API keys, verified against configured digests. */
        API_KEY,

        /** OAuth2 / JWT bearer tokens. The intended production scheme. */
        OAUTH2
    }

    private Mode mode = Mode.NONE;

    /** Keys accepted in {@link Mode#API_KEY}. */
    private List<ApiKey> apiKeys = List.of();

    public Mode getMode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public List<ApiKey> getApiKeys() {
        return apiKeys;
    }

    public void setApiKeys(List<ApiKey> apiKeys) {
        this.apiKeys = apiKeys == null ? List.of() : List.copyOf(apiKeys);
    }

    /**
     * One issued API key.
     *
     * <p>{@code digest} is the SHA-256 hex of the key, never the key. Generate one
     * with:
     *
     * <pre>{@code printf '%s' "$KEY" | shasum -a 256}</pre>
     */
    public static class ApiKey {

        /** Identifier for audit and revocation. */
        private String id;

        /** The application this key is issued to; authoritative over any header. */
        private String application;

        /** SHA-256 hex digest of the key. */
        private String digest;

        /** Scopes granted, without the {@code SCOPE_} prefix. */
        private List<String> scopes = List.of();

        public String id() {
            return id;
        }

        public String application() {
            return application;
        }

        public String digest() {
            return digest;
        }

        public List<String> scopes() {
            return scopes;
        }

        public void setId(String id) {
            this.id = id;
        }

        public void setApplication(String application) {
            this.application = application;
        }

        public void setDigest(String digest) {
            this.digest = digest;
        }

        public void setScopes(List<String> scopes) {
            this.scopes = scopes == null ? List.of() : List.copyOf(scopes);
        }
    }
}
