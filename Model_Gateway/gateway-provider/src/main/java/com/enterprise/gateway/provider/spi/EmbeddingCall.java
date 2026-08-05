package com.enterprise.gateway.provider.spi;

import com.enterprise.gateway.auth.VendorCredential;
import com.enterprise.gateway.capabilities.ModelCapabilities;
import com.enterprise.gateway.common.model.EmbeddingRequest;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import java.util.Objects;

/**
 * The embedding counterpart of {@link ProviderCall}.
 *
 * @param request      the neutral embedding request
 * @param deployment   the endpoint to call
 * @param model        the provider-native embedding model
 * @param credential   a live credential
 * @param capabilities what this model can do
 */
public record EmbeddingCall(
        EmbeddingRequest request,
        ProviderDeployment deployment,
        String model,
        VendorCredential credential,
        ModelCapabilities capabilities) {

    public EmbeddingCall {
        Objects.requireNonNull(request, "request must not be null");
        Objects.requireNonNull(deployment, "deployment must not be null");
        Objects.requireNonNull(model, "model must not be null");
        Objects.requireNonNull(credential, "credential must not be null");
        capabilities = capabilities == null ? ModelCapabilities.MINIMAL : capabilities;
    }

    public String providerId() {
        return deployment.providerId();
    }
}
