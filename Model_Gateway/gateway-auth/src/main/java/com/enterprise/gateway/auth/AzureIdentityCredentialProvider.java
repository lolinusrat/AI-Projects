package com.enterprise.gateway.auth;

import com.azure.core.credential.TokenCredential;
import com.azure.core.credential.TokenRequestContext;
import com.azure.identity.DefaultAzureCredentialBuilder;
import com.enterprise.gateway.common.error.AuthenticationException;
import reactor.core.publisher.Mono;

/**
 * Acquires an Entra ID token for Azure OpenAI.
 *
 * <p>The managed-identity alternative to Azure OpenAI's {@code api-key} header.
 * Preferred wherever it is available for the same reason as
 * {@link AwsIamCredentialProvider}: no long-lived secret exists to be rotated,
 * leaked or forgotten, and access is revoked by changing a role assignment
 * rather than by redeploying the gateway.
 *
 * <p>Azure's SDK returns a {@code Mono}, so no thread is blocked acquiring the
 * token — and the token itself is cached by {@link VendorCredentialStore}
 * against the expiry Azure reports.
 */
public class AzureIdentityCredentialProvider implements CredentialProvider {

    /** The scope Azure OpenAI data-plane calls are issued against. */
    public static final String COGNITIVE_SERVICES_SCOPE = "https://cognitiveservices.azure.com/.default";

    /** Descriptor property overriding the token scope. */
    public static final String PROP_SCOPE = "scope";

    private final TokenCredential tokenCredential;

    public AzureIdentityCredentialProvider() {
        this(new DefaultAzureCredentialBuilder().build());
    }

    public AzureIdentityCredentialProvider(TokenCredential tokenCredential) {
        this.tokenCredential = tokenCredential;
    }

    @Override
    public String type() {
        return "azure-identity";
    }

    @Override
    public Mono<VendorCredential> resolve(CredentialDescriptor descriptor, String providerId) {
        String scope = descriptor.property(PROP_SCOPE, COGNITIVE_SERVICES_SCOPE);
        TokenRequestContext context = new TokenRequestContext().addScopes(scope);

        return tokenCredential.getToken(context)
                .map(token -> (VendorCredential) VendorCredential.HeaderCredential.bearer(
                        token.getToken(),
                        token.getExpiresAt() == null ? null : token.getExpiresAt().toInstant()))
                .onErrorMap(e -> new AuthenticationException(providerId,
                        "Entra ID token acquisition failed: " + e.getMessage(), e));
    }
}
