package com.enterprise.gateway.auth;

import reactor.core.publisher.Mono;

/**
 * Supplies no credential.
 *
 * <p>For self-hosted deployments where the network is the boundary — vLLM and
 * Ollama behind a mesh that already does mTLS. Explicit rather than implicit:
 * a deployment with no credential says so in the catalog, so "this provider is
 * unauthenticated" is a reviewable configuration decision rather than an
 * omission nobody noticed.
 */
public class NoCredentialProvider implements CredentialProvider {

    @Override
    public String type() {
        return CredentialDescriptor.TYPE_NONE;
    }

    @Override
    public Mono<VendorCredential> resolve(CredentialDescriptor descriptor, String providerId) {
        return Mono.just(VendorCredential.NoCredential.INSTANCE);
    }
}
