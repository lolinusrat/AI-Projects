package com.enterprise.gateway.auth;

import com.enterprise.gateway.common.error.AuthenticationException;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import reactor.core.publisher.Mono;

/**
 * The one place vendor credentials are obtained, cached and refreshed.
 *
 * <p>Every provider call goes through here, which is the point: there is
 * exactly one component in the platform holding vendor secrets, so a key
 * rotation is one deployment and a leak has one blast radius. Adapters receive
 * a resolved {@link VendorCredential} and never see a reference, a secret store
 * or a token endpoint.
 *
 * <h2>Caching</h2>
 *
 * <p>Resolution is cached per deployment with three properties worth stating:
 *
 * <ul>
 *   <li><strong>Single flight.</strong> Concurrent requests for the same
 *       uncached credential share one resolution. Without this, a cold start
 *       under load sends one token request per in-flight call, and OAuth
 *       endpoints rate-limit long before a model does.
 *   <li><strong>Refresh before expiry.</strong> Tokens are re-resolved
 *       {@link #REFRESH_MARGIN} before they expire, so a request never picks up
 *       a credential that dies in flight.
 *   <li><strong>A ceiling even on static keys.</strong> An API key reports no
 *       expiry and could be cached forever, but then rotating it would require
 *       restarting the gateway. Capping the entry at {@link #MAX_TTL} means a
 *       rotated key is picked up within minutes, unattended.
 * </ul>
 *
 * <p>Failures are deliberately <em>not</em> cached. A cached authentication
 * failure would keep a provider down for the full TTL after an operator had
 * already fixed the secret.
 */
public class VendorCredentialStore {

    /** How long before expiry a credential is re-resolved. */
    public static final Duration REFRESH_MARGIN = Duration.ofSeconds(60);

    /** Ceiling on any cache entry, so rotated static secrets are picked up without a restart. */
    public static final Duration MAX_TTL = Duration.ofMinutes(10);

    private final Map<String, CredentialProvider> providers;
    private final Map<String, Mono<VendorCredential>> cache = new ConcurrentHashMap<>();

    public VendorCredentialStore(List<CredentialProvider> credentialProviders) {
        Map<String, CredentialProvider> byType = new HashMap<>();
        for (CredentialProvider provider : credentialProviders) {
            byType.put(provider.type(), provider);
        }
        this.providers = Map.copyOf(byType);
    }

    /**
     * Resolves the credential for one deployment, from cache when possible.
     *
     * @param descriptor   how to obtain it
     * @param providerId   the provider being called
     * @param deploymentId the deployment, which is part of the cache key because one provider
     *                     routinely has several deployments on different credentials
     */
    public Mono<VendorCredential> credentialFor(CredentialDescriptor descriptor,
                                                String providerId,
                                                String deploymentId) {
        CredentialProvider provider = providers.get(descriptor.type());
        if (provider == null) {
            return Mono.error(new AuthenticationException(providerId,
                    "no credential provider registered for type '" + descriptor.type()
                            + "'; known types are " + providers.keySet()));
        }

        String key = providerId + "/" + deploymentId + "/" + descriptor.type();
        return cache.computeIfAbsent(key, k -> provider.resolve(descriptor, providerId)
                .cache(VendorCredentialStore::ttlFor,
                        error -> Duration.ZERO,
                        () -> Duration.ZERO));
    }

    /** Drops a cached credential, so the next request re-resolves it. Used after a rotation. */
    public void evict(String providerId, String deploymentId) {
        cache.keySet().removeIf(key -> key.startsWith(providerId + "/" + deploymentId + "/"));
    }

    /** Drops every cached credential. */
    public void evictAll() {
        cache.clear();
    }

    /** The credential types this store can resolve, for the operations endpoint. */
    public java.util.Set<String> supportedTypes() {
        return providers.keySet();
    }

    /**
     * How long a resolved credential may be cached.
     *
     * <p>Shorter of "until shortly before it expires" and {@link #MAX_TTL}. A
     * credential already inside the refresh margin is not cached at all, which
     * is correct rather than wasteful: caching it would hand the next request a
     * credential about to die.
     */
    private static Duration ttlFor(VendorCredential credential) {
        Instant expiresAt = credential.expiresAt();
        if (expiresAt == null) {
            return MAX_TTL;
        }
        Duration untilRefresh = Duration.between(Instant.now(), expiresAt).minus(REFRESH_MARGIN);
        if (untilRefresh.isNegative() || untilRefresh.isZero()) {
            return Duration.ZERO;
        }
        return untilRefresh.compareTo(MAX_TTL) < 0 ? untilRefresh : MAX_TTL;
    }
}
