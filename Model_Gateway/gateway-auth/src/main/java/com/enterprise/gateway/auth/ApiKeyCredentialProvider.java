package com.enterprise.gateway.auth;

import java.util.Objects;
import reactor.core.publisher.Mono;

/**
 * Places a static key from the secret store into a header.
 *
 * <p>The header name is per-deployment because the vendors disagree and there
 * is no winning default: OpenAI wants {@code Authorization: Bearer}, Anthropic
 * wants {@code x-api-key}, Azure OpenAI wants {@code api-key}, Gemini wants
 * {@code x-goog-api-key}. Encoding that in configuration rather than in each
 * adapter keeps the four of them sharing one code path.
 */
public class ApiKeyCredentialProvider implements CredentialProvider {

    /** Header name used when a descriptor does not specify one. */
    public static final String DEFAULT_HEADER = "Authorization";

    private final SecretStore secretStore;

    public ApiKeyCredentialProvider(SecretStore secretStore) {
        this.secretStore = Objects.requireNonNull(secretStore, "secretStore must not be null");
    }

    @Override
    public String type() {
        return "api-key";
    }

    @Override
    public Mono<VendorCredential> resolve(CredentialDescriptor descriptor, String providerId) {
        String header = descriptor.headerName() == null ? DEFAULT_HEADER : descriptor.headerName();
        return secretStore.resolve(descriptor.ref())
                .map(secret -> DEFAULT_HEADER.equalsIgnoreCase(header)
                        ? VendorCredential.HeaderCredential.bearer(secret, null)
                        : VendorCredential.HeaderCredential.header(header, secret));
    }
}
