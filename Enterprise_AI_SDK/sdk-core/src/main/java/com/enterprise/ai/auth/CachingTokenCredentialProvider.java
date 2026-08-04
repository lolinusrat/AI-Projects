package com.enterprise.ai.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * Wraps a token source (OAuth2 client credentials, a workload identity
 * exchange, an inbound JWT relay) and caches the result until shortly before it
 * expires.
 *
 * <p>Refresh happens under a lock so a burst of concurrent requests triggers one
 * token fetch rather than one per thread — the failure mode that turns an
 * identity provider into the bottleneck for an AI platform.
 */
public class CachingTokenCredentialProvider implements CredentialProvider {

    private final Supplier<Token> tokenSource;
    private final String headerName;
    private final String valuePrefix;
    private final Duration refreshSkew;
    private final ReentrantLock lock = new ReentrantLock();

    private volatile Token cached;

    /**
     * @param tokenSource fetches a fresh token; called only when the cache is cold or stale
     * @param headerName  header to set, typically {@code Authorization}
     * @param valuePrefix prefix for the header value, typically {@code "Bearer "}
     * @param refreshSkew how long before expiry to refresh
     */
    public CachingTokenCredentialProvider(Supplier<Token> tokenSource, String headerName,
                                          String valuePrefix, Duration refreshSkew) {
        this.tokenSource = tokenSource;
        this.headerName = headerName;
        this.valuePrefix = valuePrefix;
        this.refreshSkew = refreshSkew;
    }

    /** OAuth2-style provider using {@code Authorization: Bearer} and a 60-second refresh skew. */
    public static CachingTokenCredentialProvider bearer(Supplier<Token> tokenSource) {
        return new CachingTokenCredentialProvider(tokenSource, "Authorization", "Bearer ", Duration.ofSeconds(60));
    }

    @Override
    public Map<String, String> headers() {
        return Map.of(headerName, valuePrefix + currentToken());
    }

    private String currentToken() {
        Token snapshot = cached;
        if (snapshot != null && !snapshot.needsRefresh(refreshSkew)) {
            return snapshot.value();
        }
        lock.lock();
        try {
            // Re-check: another thread may have refreshed while this one waited.
            snapshot = cached;
            if (snapshot != null && !snapshot.needsRefresh(refreshSkew)) {
                return snapshot.value();
            }
            Token fresh = tokenSource.get();
            cached = fresh;
            return fresh.value();
        } finally {
            lock.unlock();
        }
    }

    /**
     * An access token and its expiry.
     *
     * @param value     the raw token
     * @param expiresAt when it stops being accepted
     */
    public record Token(String value, Instant expiresAt) {

        boolean needsRefresh(Duration skew) {
            return Instant.now().plus(skew).isAfter(expiresAt);
        }
    }
}
