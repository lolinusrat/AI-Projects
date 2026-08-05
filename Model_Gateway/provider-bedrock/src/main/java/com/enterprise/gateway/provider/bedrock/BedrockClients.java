package com.enterprise.gateway.provider.bedrock;

import com.enterprise.gateway.auth.VendorCredential;
import com.enterprise.gateway.common.error.AuthenticationException;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import software.amazon.awssdk.core.client.config.ClientOverrideConfiguration;
import software.amazon.awssdk.http.nio.netty.NettyNioAsyncHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.bedrockruntime.BedrockRuntimeAsyncClient;

/**
 * Builds and caches one Bedrock client per deployment.
 *
 * <p>Bedrock is the only provider here that is not plain HTTP from the
 * gateway's point of view. SigV4 signs over the request body, so the signing
 * has to happen inside a client that owns the serialisation — which means the
 * AWS SDK, and means this adapter bypasses {@code ProviderWebClients} entirely.
 *
 * <p>Caching matters for the same reason it does elsewhere: an SDK client owns
 * a connection pool and an event-loop group, and building one per request would
 * leak threads at a rate proportional to traffic.
 */
public class BedrockClients {

    private final ConcurrentHashMap<String, BedrockRuntimeAsyncClient> clients = new ConcurrentHashMap<>();

    /**
     * The client for a deployment.
     *
     * @throws AuthenticationException if the deployment is not configured with an AWS identity,
     *         which is a catalog error rather than a runtime one — Bedrock cannot be reached
     *         with an API key, and saying so plainly beats an opaque 403
     */
    public BedrockRuntimeAsyncClient forDeployment(ProviderDeployment deployment, VendorCredential credential) {
        if (!(credential instanceof VendorCredential.AwsIdentityCredential aws)) {
            throw new AuthenticationException(deployment.providerId(),
                    "Bedrock needs an 'aws-iam' credential; this deployment is configured with '"
                            + deployment.credential().type() + "'");
        }
        return clients.computeIfAbsent(deployment.deploymentId(), id -> build(deployment, aws));
    }

    private BedrockRuntimeAsyncClient build(ProviderDeployment deployment,
                                            VendorCredential.AwsIdentityCredential aws) {
        return BedrockRuntimeAsyncClient.builder()
                .region(Region.of(aws.region()))
                .credentialsProvider(aws.credentialsProvider())
                .httpClientBuilder(NettyNioAsyncHttpClient.builder()
                        .connectionTimeout(deployment.connectTimeout())
                        .maxConcurrency(200)
                        // Matches the deployment's own ceiling so a slow Bedrock call is
                        // cut off by the same timeout every other provider obeys, rather
                        // than by whatever the SDK happens to default to.
                        .readTimeout(deployment.timeout()))
                .overrideConfiguration(ClientOverrideConfiguration.builder()
                        .apiCallTimeout(deployment.timeout().plus(Duration.ofSeconds(5)))
                        // Retries are the gateway's job. The SDK retrying underneath the
                        // circuit breaker would hide failures from health accounting and
                        // multiply a single logical attempt into several billed ones.
                        .retryStrategy(software.amazon.awssdk.retries.DefaultRetryStrategy.doNotRetry())
                        .build())
                .build();
    }

    /** Discards a cached client, closing its connection pool. */
    public void invalidate(String deploymentId) {
        BedrockRuntimeAsyncClient client = clients.remove(deploymentId);
        if (client != null) {
            client.close();
        }
    }

    /** Closes every client. Called on shutdown. */
    public void closeAll() {
        clients.values().forEach(BedrockRuntimeAsyncClient::close);
        clients.clear();
    }
}
