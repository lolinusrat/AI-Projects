package com.enterprise.ai.auth;

import java.util.Map;

/**
 * Supplies the credentials a provider adapter needs, without the adapter
 * knowing how they were obtained.
 *
 * <p>The same adapter therefore works whether the deployment authenticates with
 * a static API key, an OAuth2 client-credentials token that rotates every
 * fifteen minutes, or a JWT propagated from the inbound request. mTLS is handled
 * a level lower, on the HTTP client's SSL bundle, and needs no headers here.
 *
 * <p>Implementations are called on every request and must be cheap: cache and
 * refresh tokens internally rather than fetching per call.
 */
@FunctionalInterface
public interface CredentialProvider {

    /**
     * Headers to attach to the outbound provider request.
     *
     * @return header name to value; never {@code null}
     */
    Map<String, String> headers();

    /** A provider that adds nothing, for local models that need no auth. */
    static CredentialProvider none() {
        return Map::of;
    }
}
