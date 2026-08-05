package com.enterprise.gateway.provider.azureopenai;

import com.enterprise.gateway.capabilities.Capability;
import com.enterprise.gateway.capabilities.ProviderCapabilities;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import com.enterprise.gateway.provider.http.ProviderWebClients;
import com.enterprise.gateway.provider.openai.OpenAICompatibleProvider;
import com.enterprise.gateway.provider.spi.EmbeddingCall;
import com.enterprise.gateway.provider.spi.ProviderCall;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.EnumSet;

/**
 * Azure OpenAI: the OpenAI wire format on Azure's addressing and identity.
 *
 * <p>The payloads are identical to OpenAI's, so the mapping is inherited
 * untouched. Three things differ, and all three are addressing or auth rather
 * than content:
 *
 * <ul>
 *   <li><strong>The model lives in the path, not the body.</strong> Azure
 *       addresses a <em>deployment</em> — an operator-chosen name for a model in
 *       a resource — as {@code /openai/deployments/{name}/chat/completions}. The
 *       {@code model} field in the body is ignored.
 *   <li><strong>An API version is mandatory</strong> as a query parameter, and
 *       it gates which features the endpoint accepts. Pinning it per deployment
 *       rather than globally is what lets one Azure resource be upgraded ahead
 *       of another.
 *   <li><strong>Authentication is {@code api-key}, or Entra ID.</strong> Both are
 *       plain headers, so the credential layer handles them with no adapter code.
 * </ul>
 *
 * <p>Note the useful consequence of Azure's naming: {@code ModelRoute.providerModel}
 * carries the Azure deployment name here rather than a model name. The catalog's
 * indirection absorbs that without any special case.
 */
public class AzureOpenAIProvider extends OpenAICompatibleProvider {

    /** Provider id, matching {@code providerId} on a deployment. */
    public static final String PROVIDER_ID = "azure-openai";

    /** Deployment property naming the API version. */
    public static final String PROP_API_VERSION = "apiVersion";

    /** Used when a deployment does not pin one. */
    public static final String DEFAULT_API_VERSION = "2024-10-21";

    public AzureOpenAIProvider(ProviderWebClients webClients, ObjectMapper objectMapper) {
        super(webClients, objectMapper);
    }

    @Override
    public String providerId() {
        return PROVIDER_ID;
    }

    @Override
    protected String chatPath(ProviderCall call) {
        return "/openai/deployments/" + call.model() + "/chat/completions"
                + "?api-version=" + apiVersion(call.deployment());
    }

    @Override
    protected String embeddingsPath(EmbeddingCall call) {
        return "/openai/deployments/" + call.model() + "/embeddings"
                + "?api-version=" + apiVersion(call.deployment());
    }

    @Override
    protected String modelsPath(ProviderDeployment deployment) {
        return "/openai/models?api-version=" + apiVersion(deployment);
    }

    private String apiVersion(ProviderDeployment deployment) {
        return deployment.property(PROP_API_VERSION, DEFAULT_API_VERSION);
    }

    @Override
    public ProviderCapabilities capabilities() {
        return new ProviderCapabilities(PROVIDER_ID, EnumSet.of(
                Capability.CHAT,
                Capability.STREAMING,
                Capability.EMBEDDINGS,
                Capability.TOOL_CALLING,
                Capability.PARALLEL_TOOL_CALLS,
                Capability.JSON_MODE,
                Capability.JSON_SCHEMA,
                Capability.VISION,
                Capability.REASONING,
                Capability.PROMPT_CACHING,
                Capability.SYSTEM_PROMPT,
                Capability.STOP_SEQUENCES,
                Capability.SEED),
                "azure-openai-chat-completions");
    }
}
