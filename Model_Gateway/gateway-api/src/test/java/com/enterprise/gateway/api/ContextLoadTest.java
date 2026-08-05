package com.enterprise.gateway.api;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.gateway.api.service.ModelGatewayService;
import com.enterprise.gateway.provider.ProviderRegistry;
import com.enterprise.gateway.routing.ModelCatalog;
import com.enterprise.gateway.token.PriceCatalog;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Verifies the whole object graph wires, and that the shipped catalog is
 * coherent.
 *
 * <p>Worth more than it looks. Most of this gateway is assembled by
 * constructor injection in one configuration class, so a wiring mistake —
 * a missing bean, an ambiguous one, a conditional that never matches — is
 * otherwise found on the first request in an environment rather than here.
 */
@SpringBootTest
@ActiveProfiles("test")
class ContextLoadTest {

    @Autowired
    private ProviderRegistry registry;

    @Autowired
    private ModelCatalog modelCatalog;

    @Autowired
    private PriceCatalog priceCatalog;

    @Autowired
    private ModelGatewayService gateway;

    @Test
    @DisplayName("every provider adapter is registered")
    void allAdaptersRegistered() {
        assertThat(registry.providers()).hasSize(7);
        assertThat(registry.providers().stream().map(p -> p.providerId()).sorted().toList())
                .containsExactly("anthropic", "azure-openai", "bedrock", "gemini",
                        "ollama", "openai", "vllm");
    }

    @Test
    @DisplayName("the shipped catalog loads into the registries")
    void catalogLoads() {
        assertThat(modelCatalog.size()).isGreaterThan(0);
        assertThat(registry.deployments()).isNotEmpty();
        assertThat(priceCatalog.size()).isGreaterThan(0);
    }

    @Test
    @DisplayName("every model profile resolves to at least one registered deployment")
    void everyProfileHasARegisteredDeployment() {
        // A profile pointing at a deployment that does not exist is a catalog
        // error that would otherwise surface as model_not_found at request time.
        modelCatalog.all().forEach(profile ->
                assertThat(profile.routes())
                        .as("routes of profile '%s'", profile.name())
                        .anySatisfy(route -> assertThat(registry.deployment(route.deploymentId()))
                                .as("deployment '%s'", route.deploymentId())
                                .isPresent()));
    }

    @Test
    @DisplayName("every enabled route's model has a catalogued price")
    void enabledRoutesArePriced() {
        // An unpriced model does not fail a request, but it does silently report
        // zero spend — so the shipped catalog should not ship with that gap.
        modelCatalog.all().forEach(profile -> profile.routes().forEach(route ->
                registry.deployment(route.deploymentId())
                        .filter(deployment -> deployment.enabled())
                        .ifPresent(deployment -> assertThat(
                                priceCatalog.find(deployment.providerId(), route.providerModel()))
                                .as("price for %s/%s", deployment.providerId(), route.providerModel())
                                .isPresent())));
    }

    @Test
    @DisplayName("the request pipeline is wired")
    void gatewayServiceIsWired() {
        assertThat(gateway).isNotNull();
    }
}
