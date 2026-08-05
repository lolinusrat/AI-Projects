package com.enterprise.gateway.provider.vllm;

import com.enterprise.gateway.capabilities.Capability;
import com.enterprise.gateway.capabilities.ProviderCapabilities;
import com.enterprise.gateway.provider.http.ProviderWebClients;
import com.enterprise.gateway.provider.openai.OpenAICompatibleProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.EnumSet;

/**
 * Self-hosted vLLM, over its OpenAI-compatible server.
 *
 * <p>Reuses the OpenAI mapping wholesale, which is the point of vLLM offering
 * that interface. What differs is the capability declaration, and the
 * differences are real rather than conservative:
 *
 * <ul>
 *   <li><strong>No prompt caching.</strong> vLLM's prefix caching is a latency
 *       optimisation with no billing dimension, so reporting cached tokens would
 *       imply a discount that does not exist.
 *   <li><strong>No JSON schema mode by default.</strong> Constrained decoding
 *       depends on a guided-decoding backend being enabled on the server, which
 *       the gateway cannot detect. Claiming it and having it silently not apply
 *       is the worst outcome; an operator whose server has it can enable the
 *       capability per model in the catalog.
 *   <li><strong>Vision depends on the served model</strong>, so it is declared
 *       here and narrowed per model by the catalog.
 * </ul>
 *
 * <p>Typically deployed with no application credential, relying on mTLS or a
 * service mesh — see {@code CredentialDescriptor.NONE}.
 */
public class VLLMProvider extends OpenAICompatibleProvider {

    /** Provider id, matching {@code providerId} on a deployment. */
    public static final String PROVIDER_ID = "vllm";

    public VLLMProvider(ProviderWebClients webClients, ObjectMapper objectMapper) {
        super(webClients, objectMapper);
    }

    @Override
    public String providerId() {
        return PROVIDER_ID;
    }

    @Override
    public ProviderCapabilities capabilities() {
        return new ProviderCapabilities(PROVIDER_ID, EnumSet.of(
                Capability.CHAT,
                Capability.STREAMING,
                Capability.EMBEDDINGS,
                Capability.TOOL_CALLING,
                Capability.JSON_MODE,
                Capability.VISION,
                Capability.SYSTEM_PROMPT,
                Capability.STOP_SEQUENCES,
                Capability.SEED),
                "openai-chat-completions");
    }
}
