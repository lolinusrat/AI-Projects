package com.enterprise.gateway.provider.spi;

import com.enterprise.gateway.auth.VendorCredential;
import com.enterprise.gateway.capabilities.ModelCapabilities;
import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import java.util.Objects;

/**
 * Everything an adapter needs to make one provider call, and nothing more.
 *
 * <p>Note what an adapter is <em>not</em> given: no catalog, no registry, no
 * credential store, no router. It receives a resolved credential and a resolved
 * model name and does one job — speak the vendor's wire format. An adapter that
 * could reach the registry would eventually make a routing decision, and
 * routing would then be spread across seven vendor-specific classes.
 *
 * @param request      the neutral request
 * @param deployment   the endpoint to call, with its timeouts and properties
 * @param model        the provider-native model name, already resolved from the profile
 * @param credential   a live credential, already resolved and cached
 * @param capabilities what this model can do, intersected with what this adapter implements
 */
public record ProviderCall(
        InferenceRequest request,
        ProviderDeployment deployment,
        String model,
        VendorCredential credential,
        ModelCapabilities capabilities) {

    public ProviderCall {
        Objects.requireNonNull(request, "request must not be null");
        Objects.requireNonNull(deployment, "deployment must not be null");
        Objects.requireNonNull(model, "model must not be null");
        Objects.requireNonNull(credential, "credential must not be null");
        capabilities = capabilities == null ? ModelCapabilities.MINIMAL : capabilities;
    }

    public String providerId() {
        return deployment.providerId();
    }

    /**
     * The output token ceiling to send, which is never left unset.
     *
     * <p>Anthropic requires {@code max_tokens} and rejects a request without it,
     * so an adapter needs a value regardless of whether the caller supplied one.
     * Defaulting to the model's own maximum preserves the caller's intent —
     * "as much as this model will give me" — rather than silently truncating at
     * some number the gateway invented.
     */
    public int effectiveMaxOutputTokens() {
        Integer requested = request.parameters().maxOutputTokens();
        if (requested == null) {
            return capabilities.maxOutputTokens();
        }
        return Math.min(requested, capabilities.maxOutputTokens());
    }
}
