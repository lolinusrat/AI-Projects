package com.enterprise.gateway.auth;

import java.time.Instant;
import java.util.Map;
import org.springframework.lang.Nullable;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;

/**
 * A resolved credential, ready to authenticate one provider call.
 *
 * <p>Two shapes, because vendors authenticate in two fundamentally different
 * ways. Most attach a header the gateway can compute once and reuse until it
 * expires. AWS signs each request over its method, path, headers and body, so
 * there is no header to precompute — the signing has to happen inside the
 * client, and the credential can only carry the identity to sign with.
 * Flattening both into "a string" is what forces a Bedrock adapter to reach
 * around the credential layer, so the abstraction admits the difference.
 *
 * <p>Instances are short-lived and hold live secrets. They are never logged,
 * never serialised, and never placed on a span or a metric — {@link #toString()}
 * is overridden on the header form specifically to make an accidental
 * {@code log.debug("{}", credential)} harmless.
 */
public sealed interface VendorCredential {

    /** When this credential stops being valid, or {@code null} if it does not expire. */
    @Nullable
    Instant expiresAt();

    /**
     * Headers to attach to the outgoing request.
     *
     * <p>Covers API keys ({@code Authorization: Bearer …}, {@code x-api-key},
     * {@code api-key}) and OAuth2 access tokens alike — from the HTTP client's
     * point of view they are the same thing, and only the resolver differs.
     */
    record HeaderCredential(Map<String, String> headers, @Nullable Instant expiresAt) implements VendorCredential {

        public HeaderCredential {
            headers = Map.copyOf(headers);
        }

        public static HeaderCredential bearer(String token, @Nullable Instant expiresAt) {
            return new HeaderCredential(Map.of("Authorization", "Bearer " + token), expiresAt);
        }

        public static HeaderCredential header(String name, String value) {
            return new HeaderCredential(Map.of(name, value), null);
        }

        /** Never reveals the secret, whatever a logger is asked to do with it. */
        @Override
        public String toString() {
            return "HeaderCredential[headers=" + headers.keySet() + ", expiresAt=" + expiresAt + "]";
        }
    }

    /**
     * An AWS identity, to be used by the AWS SDK's own SigV4 signer.
     *
     * @param credentialsProvider the identity to sign with
     * @param region              the region whose endpoint will be called
     */
    record AwsIdentityCredential(AwsCredentialsProvider credentialsProvider, String region)
            implements VendorCredential {

        @Override
        @Nullable
        public Instant expiresAt() {
            // Session-token rotation is the SDK provider's job, and it refreshes
            // transparently. Reporting an expiry here would make the gateway's
            // cache evict a credential the SDK is perfectly happy to keep using.
            return null;
        }

        @Override
        public String toString() {
            return "AwsIdentityCredential[region=" + region + "]";
        }
    }

    /**
     * No credential.
     *
     * <p>The normal case for self-hosted vLLM and Ollama behind a service mesh,
     * where mTLS at the transport <em>is</em> the authentication and an
     * application-layer token would add nothing.
     */
    record NoCredential() implements VendorCredential {

        public static final NoCredential INSTANCE = new NoCredential();

        @Override
        @Nullable
        public Instant expiresAt() {
            return null;
        }
    }
}
