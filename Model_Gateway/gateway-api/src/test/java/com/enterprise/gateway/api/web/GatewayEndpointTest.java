package com.enterprise.gateway.api.web;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.gateway.api.catalog.CatalogRefresher;
import com.enterprise.gateway.api.catalog.CatalogSource;
import com.enterprise.gateway.auth.CredentialDescriptor;
import com.enterprise.gateway.capabilities.Capability;
import com.enterprise.gateway.capabilities.ModelCapabilities;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import com.enterprise.gateway.routing.ModelProfile;
import com.enterprise.gateway.routing.ModelRoute;
import com.enterprise.gateway.routing.RoutingPolicy;
import com.enterprise.gateway.token.ModelPrice;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Exercises the published API end to end, over real HTTP, through the real
 * pipeline, against a stubbed vendor.
 *
 * <p>Nothing here is mocked except the vendor itself. The request is
 * deserialised by the real controller, validated by real admission control,
 * routed by the real router, dispatched by the real adapter, priced from the
 * real catalog and serialised by the real protocol types — which is the only
 * arrangement in which the wire contract is actually under test.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(GatewayEndpointTest.StubbedVendorCatalog.class)
class GatewayEndpointTest {

    private static final MockWebServer VENDOR = new MockWebServer();

    static {
        try {
            VENDOR.start();
        } catch (Exception e) {
            throw new IllegalStateException("could not start the stub vendor", e);
        }
    }

    @Autowired
    private WebTestClient client;

    @Autowired
    private CatalogRefresher refresher;

    @BeforeEach
    void loadCatalog() {
        refresher.refresh();
    }

    @AfterAll
    static void stopVendor() throws Exception {
        VENDOR.shutdown();
    }

    @Test
    @DisplayName("a chat request is served, priced and reported without any vendor detail leaking")
    void servesChatRequest() {
        VENDOR.enqueue(new MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""
                        {
                          "id": "chatcmpl-1",
                          "model": "test-model",
                          "choices": [{"index":0,"message":{"role":"assistant","content":"hello back"},
                                       "finish_reason":"stop"}],
                          "usage": {"prompt_tokens": 1000000, "completion_tokens": 1000000}
                        }
                        """));

        client.post().uri("/internal/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "modelProfile", "test-chat",
                        "messages", List.of(Map.of("role", "user",
                                "content", List.of(Map.of("type", "text", "text", "hello")))),
                        "attribution", Map.of("applicationId", "test-app", "tenantId", "tenant-a")))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.text").isEqualTo("hello back")
                .jsonPath("$.modelProfile").isEqualTo("test-chat")
                .jsonPath("$.provider").isEqualTo("openai")
                .jsonPath("$.finishReason").isEqualTo("STOP")
                .jsonPath("$.usage.inputTokens").isEqualTo(1000000)
                // 1M in at 1.00/M plus 1M out at 2.00/M.
                .jsonPath("$.cost.totalCost").isEqualTo(3.0)
                .jsonPath("$.attempts").isEqualTo(1);
    }

    @Test
    @DisplayName("failover moves to the second deployment and reports the trail")
    void failsOverAndReportsTheTrail() {
        VENDOR.enqueue(new MockResponse().setResponseCode(503).setBody("{\"error\":\"overloaded\"}"));
        VENDOR.enqueue(new MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""
                        {"id":"chatcmpl-2","model":"test-model",
                         "choices":[{"index":0,"message":{"role":"assistant","content":"second try"},
                                     "finish_reason":"stop"}],
                         "usage":{"prompt_tokens":10,"completion_tokens":5}}
                        """));

        client.post().uri("/internal/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "modelProfile", "test-chat",
                        "messages", List.of(Map.of("role", "user",
                                "content", List.of(Map.of("type", "text", "text", "hello")))),
                        "attribution", Map.of("applicationId", "test-app")))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.text").isEqualTo("second try")
                .jsonPath("$.attempts").isEqualTo(2)
                .jsonPath("$.deployment").isEqualTo("vendor-secondary")
                .jsonPath("$.routingTrail[0].outcome").isEqualTo("FAILED")
                .jsonPath("$.routingTrail[1].outcome").isEqualTo("SUCCESS");
    }

    @Test
    @DisplayName("an unknown profile is a typed 404, not a stack trace")
    void unknownProfileIsTyped() {
        client.post().uri("/internal/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "modelProfile", "does-not-exist",
                        "messages", List.of(Map.of("role", "user",
                                "content", List.of(Map.of("type", "text", "text", "hello")))),
                        "attribution", Map.of("applicationId", "test-app")))
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.error.type").isEqualTo("model_not_found")
                .jsonPath("$.error.details.retryable").isEqualTo(false);
    }

    @Test
    @DisplayName("a request needing an unsupported capability is refused before any vendor call")
    void refusesUnsupportedCapability() {
        int callsBefore = VENDOR.getRequestCount();

        client.post().uri("/internal/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of(
                        "modelProfile", "test-chat",
                        "messages", List.of(Map.of("role", "user", "content", List.of(
                                Map.of("type", "image", "mediaType", "image/png", "data", "aGVsbG8=")))),
                        "attribution", Map.of("applicationId", "test-app")))
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.error.type").isEqualTo("model_not_found");

        // The point of checking up front: no vendor was called, so no token was
        // spent discovering something the catalog already knew.
        assertThat(VENDOR.getRequestCount()).isEqualTo(callsBefore);
    }

    @Test
    @DisplayName("a malformed body is a typed 400")
    void malformedBodyIsTyped() {
        client.post().uri("/internal/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(Map.of("modelProfile", "test-chat"))
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.error.type").isEqualTo("invalid_request");
    }

    @Test
    @DisplayName("the model listing exposes profiles and capabilities, never vendor model names")
    void modelListingHidesVendorModels() {
        client.get().uri("/internal/models")
                .exchange()
                .expectStatus().isOk()
                .expectBody(String.class)
                .value(body -> {
                    assertThat(body).contains("test-chat");
                    assertThat(body).contains("chat");
                    // If a caller could read the concrete model it would eventually pin
                    // one, and the indirection that makes migration a catalog edit
                    // would be gone.
                    assertThat(body).doesNotContain("test-model");
                });
    }

    @Test
    @DisplayName("health reports up while deployments are serving")
    void reportsHealth() {
        client.get().uri("/internal/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("up")
                .jsonPath("$.profiles").isEqualTo(1);
    }

    @Test
    @DisplayName("the provider listing is an operations view of deployments and their health")
    void listsProviders() {
        client.get().uri("/internal/providers")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[?(@.provider == 'openai')].wireProtocol")
                .isEqualTo(List.of("openai-chat-completions"));
    }

    /**
     * A catalog pointing at the stub vendor.
     *
     * <p>Replaces the shipped one wholesale rather than overriding individual
     * properties, and exercises the same {@link CatalogSource} seam a real
     * control-plane feed would use. Marked primary rather than relying on the
     * production bean's {@code @ConditionalOnMissingBean}: that condition is
     * evaluated while the production configuration class is processed, which is
     * not guaranteed to be after a test configuration has contributed its own.
     */
    @TestConfiguration
    static class StubbedVendorCatalog {

        @Bean
        @Primary
        CatalogSource testCatalogSource() {
            String baseUrl = VENDOR.url("/v1").toString();

            CredentialDescriptor credential = new CredentialDescriptor(
                    "api-key", "literal-test-key", "Authorization", null, Map.of());

            ProviderDeployment primary = ProviderDeployment.builder("vendor-primary", "openai")
                    .baseUrl(baseUrl).credential(credential).timeout(Duration.ofSeconds(5)).build();
            ProviderDeployment secondary = ProviderDeployment.builder("vendor-secondary", "openai")
                    .baseUrl(baseUrl).credential(credential).timeout(Duration.ofSeconds(5)).build();

            ModelCapabilities textOnly = ModelCapabilities.builder()
                    .supports(Capability.CHAT, Capability.STREAMING, Capability.SYSTEM_PROMPT)
                    .contextWindow(128_000).maxOutputTokens(4_096)
                    .build();

            ModelProfile profile = new ModelProfile("test-chat", "Stubbed profile for tests",
                    List.of(new ModelRoute("vendor-primary", "test-model", textOnly, 10, 1),
                            new ModelRoute("vendor-secondary", "test-model", textOnly, 20, 1)),
                    RoutingPolicy.DEFAULT);

            ModelPrice price = new ModelPrice("openai", "test-model",
                    new BigDecimal("1.00"), new BigDecimal("2.00"), null, null, "USD");

            return () -> new CatalogSource.Snapshot(
                    List.of(primary, secondary), List.of(profile), List.of(price));
        }
    }
}
