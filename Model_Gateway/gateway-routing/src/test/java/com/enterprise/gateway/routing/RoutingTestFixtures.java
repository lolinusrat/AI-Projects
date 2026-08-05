package com.enterprise.gateway.routing;

import com.enterprise.gateway.capabilities.Capability;
import com.enterprise.gateway.capabilities.ModelCapabilities;
import com.enterprise.gateway.capabilities.ProviderCapabilities;
import com.enterprise.gateway.common.model.ChatResponse;
import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.common.model.Message;
import com.enterprise.gateway.common.model.RequestAttribution;
import com.enterprise.gateway.common.model.StreamChunk;
import com.enterprise.gateway.common.model.TokenUsage;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import com.enterprise.gateway.provider.spi.ModelProvider;
import com.enterprise.gateway.provider.spi.ProviderCall;
import java.time.Duration;
import java.util.EnumSet;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Shared fixtures for the routing tests. */
final class RoutingTestFixtures {

    static final ModelCapabilities FULL = ModelCapabilities.builder()
            .supports(Capability.CHAT, Capability.STREAMING, Capability.TOOL_CALLING,
                    Capability.SYSTEM_PROMPT, Capability.VISION)
            .contextWindow(200_000)
            .maxOutputTokens(8_192)
            .build();

    static final ModelCapabilities TEXT_ONLY = ModelCapabilities.builder()
            .supports(Capability.CHAT, Capability.STREAMING, Capability.SYSTEM_PROMPT)
            .contextWindow(8_192)
            .maxOutputTokens(2_048)
            .build();

    private RoutingTestFixtures() {
    }

    static InferenceRequest request(String profile) {
        return InferenceRequest.builder()
                .modelProfile(profile)
                .attribution(RequestAttribution.ofApplication("test-app"))
                .message(Message.user("hello"))
                .build();
    }

    static InferenceRequest requestInRegion(String profile, String region) {
        return InferenceRequest.builder()
                .modelProfile(profile)
                .attribution(new RequestAttribution(null, "test-app", null, null, region, null))
                .message(Message.user("hello"))
                .build();
    }

    static ProviderDeployment deployment(String id, String provider, String region) {
        return ProviderDeployment.builder(id, provider)
                .baseUrl("http://localhost")
                .region(region)
                .build();
    }

    static ResolvedTarget target(String provider, String deploymentId, String model, int priority) {
        return new ResolvedTarget("enterprise-chat", new StubProvider(provider),
                deployment(deploymentId, provider, "global"), model, FULL, priority, 1);
    }

    /** A provider adapter that does nothing, for tests that only exercise routing. */
    static final class StubProvider implements ModelProvider {

        private final String providerId;

        StubProvider(String providerId) {
            this.providerId = providerId;
        }

        @Override
        public String providerId() {
            return providerId;
        }

        @Override
        public ProviderCapabilities capabilities() {
            return new ProviderCapabilities(providerId,
                    EnumSet.of(Capability.CHAT, Capability.STREAMING, Capability.TOOL_CALLING,
                            Capability.SYSTEM_PROMPT, Capability.VISION, Capability.EMBEDDINGS),
                    "stub");
        }

        @Override
        public Mono<ChatResponse> chat(ProviderCall call) {
            return Mono.just(ChatResponse.text(providerId, call.model(), "ok",
                    com.enterprise.gateway.common.model.FinishReason.STOP,
                    TokenUsage.of(10, 5), Duration.ofMillis(10)));
        }

        @Override
        public Flux<StreamChunk> stream(ProviderCall call) {
            return Flux.just(
                    StreamChunk.start(providerId, call.model()),
                    StreamChunk.text("ok"),
                    StreamChunk.complete(TokenUsage.of(10, 5), null,
                            com.enterprise.gateway.common.model.FinishReason.STOP));
        }
    }
}
