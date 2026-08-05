package com.enterprise.gateway.auth;

import com.enterprise.gateway.common.error.AuthenticationException;
import reactor.core.publisher.Mono;
import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;

/**
 * Supplies an AWS identity for Bedrock, resolved by the SDK's default chain.
 *
 * <p>The default chain is the right answer in every deployment shape that
 * matters: an IRSA-annotated service account on EKS, an instance profile on
 * EC2, a task role on ECS, and a developer's SSO profile locally — all without
 * a key ever being written into gateway configuration. That is why there is no
 * option here to supply a static access key: making the insecure path
 * unavailable is more effective than documenting that it should not be used.
 *
 * <p>This provider hands back the identity rather than a header, because SigV4
 * signs over the request body and can only happen inside the Bedrock client.
 * See {@link VendorCredential.AwsIdentityCredential}.
 */
public class AwsIamCredentialProvider implements CredentialProvider {

    /** Descriptor property naming the region whose Bedrock endpoint will be called. */
    public static final String PROP_REGION = "region";

    private final AwsCredentialsProvider credentialsProvider;

    public AwsIamCredentialProvider() {
        this(DefaultCredentialsProvider.create());
    }

    public AwsIamCredentialProvider(AwsCredentialsProvider credentialsProvider) {
        this.credentialsProvider = credentialsProvider;
    }

    @Override
    public String type() {
        return "aws-iam";
    }

    @Override
    public Mono<VendorCredential> resolve(CredentialDescriptor descriptor, String providerId) {
        String region = descriptor.property(PROP_REGION);
        if (region == null || region.isBlank()) {
            return Mono.error(new AuthenticationException(providerId,
                    "an aws-iam credential needs a '" + PROP_REGION + "' property"));
        }
        return Mono.just(new VendorCredential.AwsIdentityCredential(credentialsProvider, region));
    }
}
