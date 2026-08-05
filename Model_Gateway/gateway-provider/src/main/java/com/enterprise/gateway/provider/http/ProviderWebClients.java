package com.enterprise.gateway.provider.http;

import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.SSLException;
import org.springframework.boot.ssl.SslBundle;
import org.springframework.boot.ssl.SslBundles;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.lang.Nullable;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;
import reactor.netty.resources.ConnectionProvider;

/**
 * Builds and caches one {@link WebClient} per deployment.
 *
 * <p>Per deployment rather than per provider, because timeouts, mTLS material
 * and connection budgets are deployment properties: a self-hosted vLLM on the
 * same cluster wants a two-second connect timeout and a client certificate,
 * while a vendor API across the internet wants neither.
 *
 * <p>Clients are cached because building one is expensive and, more
 * importantly, because a fresh client means a fresh connection pool. Creating
 * one per request would open a new TLS connection per request — several round
 * trips of handshake added to every call, and a steady leak of sockets.
 *
 * <h2>Buffer sizing</h2>
 *
 * <p>The codec limit is raised well above Spring's 256 KB default. That default
 * is sized for ordinary JSON APIs; a vision request carrying base64 images, or
 * a long-context completion, exceeds it routinely, and the resulting
 * {@code DataBufferLimitException} surfaces as a confusing mapping error rather
 * than as anything resembling "your payload is large".
 */
public class ProviderWebClients {

    /** Codec ceiling. Large enough for base64 image payloads and long-context completions. */
    public static final int MAX_IN_MEMORY_BYTES = 32 * 1024 * 1024;

    private final WebClient.Builder baseBuilder;
    private final SslBundles sslBundles;
    private final ConnectionProvider connectionProvider;
    private final ConcurrentHashMap<String, WebClient> clients = new ConcurrentHashMap<>();

    public ProviderWebClients(WebClient.Builder baseBuilder, @Nullable SslBundles sslBundles) {
        this.baseBuilder = baseBuilder;
        this.sslBundles = sslBundles;
        this.connectionProvider = ConnectionProvider.builder("model-gateway-providers")
                .maxConnections(500)
                // Bounded rather than unbounded: if every connection is busy, queueing
                // forever converts provider slowness into gateway memory growth. Failing
                // the acquisition surfaces the saturation to the router, which can fail over.
                .pendingAcquireMaxCount(1_000)
                .pendingAcquireTimeout(Duration.ofSeconds(10))
                // Vendors close idle keep-alives aggressively; evicting first avoids
                // the race where a request is written onto a socket already being closed.
                .maxIdleTime(Duration.ofSeconds(45))
                .maxLifeTime(Duration.ofMinutes(10))
                .evictInBackground(Duration.ofSeconds(30))
                .build();
    }

    /** The client for a deployment, built on first use. */
    public WebClient forDeployment(ProviderDeployment deployment) {
        return clients.computeIfAbsent(deployment.deploymentId(), id -> build(deployment));
    }

    /** Discards a cached client, so the next call rebuilds it. Used when a deployment's config changes. */
    public void invalidate(String deploymentId) {
        clients.remove(deploymentId);
    }

    private WebClient build(ProviderDeployment deployment) {
        HttpClient httpClient = HttpClient.create(connectionProvider)
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, (int) deployment.connectTimeout().toMillis())
                .responseTimeout(deployment.timeout())
                .doOnConnected(connection -> connection.addHandlerLast(
                        new ReadTimeoutHandler(deployment.timeout().toMillis(), TimeUnit.MILLISECONDS)))
                .compress(true);

        httpClient = applyMutualTls(httpClient, deployment);

        WebClient.Builder builder = baseBuilder.clone()
                .clientConnector(new ReactorClientHttpConnector(httpClient))
                .codecs(codecs -> codecs.defaultCodecs().maxInMemorySize(MAX_IN_MEMORY_BYTES));

        if (deployment.baseUrl() != null) {
            builder.baseUrl(deployment.baseUrl());
        }
        return builder.build();
    }

    /**
     * Attaches the deployment's client certificate, if it has one.
     *
     * <p>mTLS is transport-level and composes with whatever application-layer
     * credential the deployment also uses — a self-hosted endpoint can present a
     * certificate and no token, and a vendor endpoint can do the reverse.
     */
    private HttpClient applyMutualTls(HttpClient httpClient, ProviderDeployment deployment) {
        String bundleName = deployment.credential().sslBundle();
        if (bundleName == null || bundleName.isBlank()) {
            return httpClient;
        }
        if (sslBundles == null) {
            throw new IllegalStateException(
                    "deployment '" + deployment.deploymentId() + "' requests SSL bundle '" + bundleName
                            + "' but no SslBundles is configured");
        }
        SslBundle bundle = sslBundles.getBundle(bundleName);
        return httpClient.secure(spec -> {
            try {
                spec.sslContext(io.netty.handler.ssl.SslContextBuilder.forClient()
                        .keyManager(bundle.getManagers().getKeyManagerFactory())
                        .trustManager(bundle.getManagers().getTrustManagerFactory())
                        .build());
            } catch (SSLException e) {
                throw new IllegalStateException(
                        "could not build the TLS context for SSL bundle '" + bundleName + "'", e);
            }
        });
    }
}
