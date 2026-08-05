package com.enterprise.gateway.auth;

import reactor.core.publisher.Mono;

/**
 * Turns a {@link CredentialDescriptor} into a live {@link VendorCredential}.
 *
 * <p>The extension point for authentication. An organisation with an internal
 * secrets broker, a hardware token service or a bespoke SPIFFE setup implements
 * this and registers it as a bean; nothing else in the gateway changes, and no
 * adapter learns about it. That is the whole reason authentication is a
 * separate module from the adapters that consume it.
 *
 * <p>Implementations must be thread-safe, and must return a {@link Mono} that
 * performs any network call lazily on subscription rather than in the method
 * body — this sits on the request path of a reactive service, and a blocking
 * token fetch here stalls an event loop for every request in flight on it.
 */
public interface CredentialProvider {

    /** The {@link CredentialDescriptor#type()} this provider handles. */
    String type();

    /**
     * Resolves the credential for one provider deployment.
     *
     * @param descriptor how to obtain it
     * @param providerId the provider being called, for error messages and metrics
     * @return the credential; the Mono errors with
     *         {@link com.enterprise.gateway.common.error.AuthenticationException} if it cannot be obtained
     */
    Mono<VendorCredential> resolve(CredentialDescriptor descriptor, String providerId);
}
