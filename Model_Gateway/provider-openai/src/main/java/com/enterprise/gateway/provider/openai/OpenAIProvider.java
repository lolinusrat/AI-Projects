package com.enterprise.gateway.provider.openai;

import com.enterprise.gateway.capabilities.Capability;
import com.enterprise.gateway.capabilities.ProviderCapabilities;
import com.enterprise.gateway.provider.http.ProviderWebClients;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.EnumSet;

/**
 * The OpenAI adapter.
 *
 * <p>Configured with a base URL of {@code https://api.openai.com/v1} and an
 * {@code api-key} credential in the {@code Authorization} header.
 *
 * <p>Declares only what this adapter has <em>implemented</em>. Audio input is
 * absent because the chat-completions mapping here does not carry it, even
 * though OpenAI offers audio models — an honest declaration produces a clean
 * capability rejection instead of a mapping failure at dispatch.
 */
public class OpenAIProvider extends OpenAICompatibleProvider {

    /** Provider id, matching {@code providerId} on a deployment. */
    public static final String PROVIDER_ID = "openai";

    public OpenAIProvider(ProviderWebClients webClients, ObjectMapper objectMapper) {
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
                Capability.PARALLEL_TOOL_CALLS,
                Capability.JSON_MODE,
                Capability.JSON_SCHEMA,
                Capability.VISION,
                Capability.REASONING,
                Capability.PROMPT_CACHING,
                Capability.SYSTEM_PROMPT,
                Capability.STOP_SEQUENCES,
                Capability.SEED),
                "openai-chat-completions");
    }
}
