package com.enterprise.gateway.routing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprise.gateway.capabilities.CapabilityResolver;
import com.enterprise.gateway.common.error.ModelNotFoundException;
import com.enterprise.gateway.common.model.ContentPart;
import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.common.model.Message;
import com.enterprise.gateway.common.model.RequestAttribution;
import com.enterprise.gateway.common.model.Role;
import com.enterprise.gateway.provider.ProviderRegistry;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ModelResolverTest {

    private ModelCatalog catalog;
    private ProviderRegistry registry;
    private ModelResolver resolver;

    @BeforeEach
    void setUp() {
        catalog = new ModelCatalog();
        registry = new ProviderRegistry(List.of(
                new RoutingTestFixtures.StubProvider("anthropic"),
                new RoutingTestFixtures.StubProvider("openai")));
        resolver = new ModelResolver(catalog, registry, new CapabilityResolver());
    }

    @Test
    @DisplayName("resolves a logical profile to concrete provider models in catalog order")
    void resolvesProfileToConcreteModels() {
        registry.register(RoutingTestFixtures.deployment("anthropic-prod", "anthropic", "global"));
        registry.register(RoutingTestFixtures.deployment("openai-prod", "openai", "global"));

        catalog.put(new ModelProfile("enterprise-chat", "",
                List.of(new ModelRoute("anthropic-prod", "claude-sonnet-5", RoutingTestFixtures.FULL, 10, 1),
                        new ModelRoute("openai-prod", "gpt-4.1", RoutingTestFixtures.FULL, 20, 1)),
                RoutingPolicy.DEFAULT));

        List<ResolvedTarget> targets = resolver.resolve(RoutingTestFixtures.request("enterprise-chat"));

        assertThat(targets).hasSize(2);
        assertThat(targets.get(0).model()).isEqualTo("claude-sonnet-5");
        assertThat(targets.get(0).providerId()).isEqualTo("anthropic");
        assertThat(targets.get(1).model()).isEqualTo("gpt-4.1");
    }

    @Test
    @DisplayName("an unknown profile says so, rather than failing obscurely later")
    void unknownProfileFailsClearly() {
        assertThatThrownBy(() -> resolver.resolve(RoutingTestFixtures.request("no-such-profile")))
                .isInstanceOf(ModelNotFoundException.class)
                .hasMessageContaining("no such profile");
    }

    @Test
    @DisplayName("a disabled deployment is not a candidate")
    void skipsDisabledDeployments() {
        registry.register(ProviderDeployment.builder("anthropic-prod", "anthropic")
                .baseUrl("http://localhost").enabled(false).build());
        registry.register(RoutingTestFixtures.deployment("openai-prod", "openai", "global"));

        catalog.put(new ModelProfile("enterprise-chat", "",
                List.of(new ModelRoute("anthropic-prod", "claude-sonnet-5", RoutingTestFixtures.FULL, 10, 1),
                        new ModelRoute("openai-prod", "gpt-4.1", RoutingTestFixtures.FULL, 20, 1)),
                RoutingPolicy.DEFAULT));

        List<ResolvedTarget> targets = resolver.resolve(RoutingTestFixtures.request("enterprise-chat"));

        assertThat(targets).hasSize(1);
        assertThat(targets.get(0).providerId()).isEqualTo("openai");
    }

    @Test
    @DisplayName("a region-pinned profile will not resolve outside its region")
    void enforcesRegionPinning() {
        registry.register(RoutingTestFixtures.deployment("anthropic-us", "anthropic", "us"));
        registry.register(RoutingTestFixtures.deployment("openai-eu", "openai", "europe"));

        catalog.put(new ModelProfile("regulated-chat", "",
                List.of(new ModelRoute("anthropic-us", "claude-sonnet-5", RoutingTestFixtures.FULL, 10, 1),
                        new ModelRoute("openai-eu", "gpt-4.1", RoutingTestFixtures.FULL, 20, 1)),
                new RoutingPolicy(RoutingPolicy.Strategy.PRIORITY, true, 3, true)));

        List<ResolvedTarget> targets = resolver.resolve(
                RoutingTestFixtures.requestInRegion("regulated-chat", "europe"));

        // Data residency is not something a healthier alternative may override.
        assertThat(targets).hasSize(1);
        assertThat(targets.get(0).deploymentId()).isEqualTo("openai-eu");
    }

    @Test
    @DisplayName("a model that cannot serve the request is dropped before routing sees it")
    void dropsIncapableRoutes() {
        registry.register(RoutingTestFixtures.deployment("anthropic-prod", "anthropic", "global"));
        registry.register(RoutingTestFixtures.deployment("openai-prod", "openai", "global"));

        catalog.put(new ModelProfile("enterprise-chat", "",
                List.of(new ModelRoute("anthropic-prod", "text-model", RoutingTestFixtures.TEXT_ONLY, 10, 1),
                        new ModelRoute("openai-prod", "vision-model", RoutingTestFixtures.FULL, 20, 1)),
                RoutingPolicy.DEFAULT));

        InferenceRequest withImage = InferenceRequest.builder()
                .modelProfile("enterprise-chat")
                .attribution(RequestAttribution.ofApplication("test-app"))
                .messages(List.of(new Message(Role.USER,
                        List.of(ContentPart.Image.inline("image/png", "aGVsbG8=")))))
                .build();

        // A text-only model will not become able to see images when the first
        // choice goes down, so keeping it as a failover candidate would only turn
        // a clear rejection into a confusing one.
        List<ResolvedTarget> targets = resolver.resolve(withImage);
        assertThat(targets).hasSize(1);
        assertThat(targets.get(0).model()).isEqualTo("vision-model");
    }

    @Test
    @DisplayName("when nothing survives filtering, the error explains why")
    void explainsWhyNothingResolved() {
        registry.register(RoutingTestFixtures.deployment("anthropic-prod", "anthropic", "global"));
        catalog.put(new ModelProfile("enterprise-chat", "",
                List.of(new ModelRoute("anthropic-prod", "text-model", RoutingTestFixtures.TEXT_ONLY, 10, 1)),
                RoutingPolicy.DEFAULT));

        InferenceRequest withImage = InferenceRequest.builder()
                .modelProfile("enterprise-chat")
                .attribution(RequestAttribution.ofApplication("test-app"))
                .messages(List.of(new Message(Role.USER,
                        List.of(ContentPart.Image.inline("image/png", "aGVsbG8=")))))
                .build();

        assertThatThrownBy(() -> resolver.resolve(withImage))
                .isInstanceOf(ModelNotFoundException.class)
                .hasMessageContaining("VISION");
    }

    @Test
    @DisplayName("a route naming a deployment this build has no adapter for is refused at registration")
    void refusesUnknownProvider() {
        assertThatThrownBy(() -> registry.register(
                ProviderDeployment.builder("mystery-prod", "mystery-vendor").build()))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("no adapter");
    }
}
