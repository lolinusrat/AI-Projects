package com.enterprise.gateway.it;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlPathEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.gateway.api.ModelGatewayApplication;
import com.enterprise.gateway.api.catalog.CatalogRefresher;
import com.enterprise.gateway.api.catalog.CatalogSource;
import com.enterprise.gateway.auth.CredentialDescriptor;
import com.enterprise.gateway.capabilities.Capability;
import com.enterprise.gateway.capabilities.ModelCapabilities;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import com.enterprise.gateway.provider.catalog.RateLimits;
import com.enterprise.gateway.routing.ModelProfile;
import com.enterprise.gateway.routing.ModelRoute;
import com.enterprise.gateway.routing.RoutingPolicy;
import com.enterprise.gateway.token.ModelPrice;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.r2dbc.core.DatabaseClient;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

/**
 * The gateway against real infrastructure: PostgreSQL for the usage ledger,
 * Redis for distributed rate limiting, WireMock for the vendor.
 *
 * <p>These are the paths the unit tests cannot reach. In-process substitutes
 * exist for both the ledger and the limiter, and they behave correctly; what
 * they cannot prove is that the Lua script actually runs in Redis, that the
 * schema Flyway applies matches the insert the ledger issues, or that a
 * connection pool survives the load. Those failures only appear against the
 * real thing.
 *
 * <p>Tagged {@code integration} and excluded from the default build. Run with
 * {@code mvn -Pintegration-tests verify}.
 */
@Tag("integration")
@Testcontainers
@SpringBootTest(classes = ModelGatewayApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(GatewayIT.StubbedVendorCatalog.class)
class GatewayIT {

    private static final PostgreSQLContainer<?> POSTGRES =
            new PostgreSQLContainer<>(DockerImageName.parse("postgres:16-alpine"))
                    .withDatabaseName("gateway")
                    .withUsername("gateway")
                    .withPassword("gateway");

    private static final GenericContainer<?> REDIS =
            new GenericContainer<>(DockerImageName.parse("redis:7-alpine")).withExposedPorts(6379);

    private static final WireMockServer VENDOR =
            new WireMockServer(WireMockConfiguration.options().dynamicPort());

    /**
     * Starts the containers and publishes their addresses as system properties.
     *
     * <p>System properties rather than {@code @DynamicPropertySource}, and the
     * reason is an ordering constraint worth recording. The gateway decides
     * whether to activate database auto-configuration in an
     * {@link org.springframework.boot.env.EnvironmentPostProcessor}, which runs
     * while the environment is being prepared — <em>before</em> a
     * {@code @DynamicPropertySource} contributes anything. Supplied that way,
     * {@code spring.r2dbc.url} would arrive after the decision to switch the
     * database off had already been taken, and the ledger bean would then be
     * created with no connection factory behind it.
     *
     * <p>System properties are visible to the post-processor, so the gateway sees
     * the same configuration a real deployment would.
     */
    @BeforeAll
    static void startInfrastructure() {
        POSTGRES.start();
        REDIS.start();
        VENDOR.start();

        System.setProperty("spring.r2dbc.url", "r2dbc:postgresql://%s:%d/gateway"
                .formatted(POSTGRES.getHost(), POSTGRES.getFirstMappedPort()));
        System.setProperty("spring.r2dbc.username", POSTGRES.getUsername());
        System.setProperty("spring.r2dbc.password", POSTGRES.getPassword());

        // Flyway runs over JDBC while the request path uses R2DBC — the same
        // database through two drivers, which is the normal arrangement for a
        // reactive service: migrations are a startup concern where blocking is
        // fine, and the request path is where it is not.
        System.setProperty("spring.flyway.url", POSTGRES.getJdbcUrl());
        System.setProperty("spring.flyway.user", POSTGRES.getUsername());
        System.setProperty("spring.flyway.password", POSTGRES.getPassword());

        System.setProperty("spring.data.redis.host", REDIS.getHost());
        System.setProperty("spring.data.redis.port", String.valueOf(REDIS.getMappedPort(6379)));

        System.setProperty("gateway.require-auth", "false");
        System.setProperty("gateway.health.probe-enabled", "false");
        System.setProperty("wiremock.port", String.valueOf(VENDOR.port()));
    }

    @AfterAll
    static void stopInfrastructure() {
        List.of("spring.r2dbc.url", "spring.r2dbc.username", "spring.r2dbc.password",
                        "spring.flyway.url", "spring.flyway.user", "spring.flyway.password",
                        "spring.data.redis.host", "spring.data.redis.port",
                        "gateway.require-auth", "gateway.health.probe-enabled", "wiremock.port")
                .forEach(System::clearProperty);

        VENDOR.stop();
        REDIS.stop();
        POSTGRES.stop();
    }

    @Autowired
    private WebTestClient client;

    @Autowired
    private DatabaseClient database;

    @Autowired
    private CatalogRefresher refresher;

    @BeforeEach
    void resetStubsAndCatalog() {
        VENDOR.resetAll();
        refresher.refresh();
    }

    @Test
    @DisplayName("a served request is written to the usage ledger with full attribution")
    void writesUsageLedgerRow() {
        stubVendorSuccess("ledger check", 1_000_000, 500_000);

        client.post().uri("/internal/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(chatBody("tenant-acme", "billing-app"))
                .exchange()
                .expectStatus().isOk();

        // Metrics deliberately exclude tenant and application because they are
        // unbounded. The ledger is where that attribution has to survive, and it
        // is the only source of record a chargeback report can be built from.
        Map<String, Object> row = database.sql("""
                        SELECT tenant_id, application_id, provider_id, model,
                               input_tokens, output_tokens, total_cost, currency, attempts
                        FROM gateway_usage_ledger
                        WHERE application_id = 'billing-app'
                        ORDER BY id DESC LIMIT 1
                        """)
                .fetch().first().block(Duration.ofSeconds(10));

        assertThat(row).isNotNull();
        assertThat(row.get("tenant_id")).isEqualTo("tenant-acme");
        assertThat(row.get("provider_id")).isEqualTo("openai");
        assertThat(((Number) row.get("input_tokens")).longValue()).isEqualTo(1_000_000);
        assertThat(((Number) row.get("output_tokens")).longValue()).isEqualTo(500_000);
        // 1M in at 1.00/M plus 0.5M out at 2.00/M.
        assertThat(new BigDecimal(row.get("total_cost").toString()))
                .isEqualByComparingTo("2.00");
        assertThat(row.get("currency")).isEqualTo("USD");
    }

    @Test
    @DisplayName("the Redis token bucket enforces the deployment's request budget")
    void enforcesRedisBackedRateLimit() {
        stubVendorSuccess("rate limited", 10, 5);

        // The catalog gives 'limited-chat' an RPM of 2. The third request must be
        // refused by Redis, not by any in-process fallback.
        for (int i = 0; i < 2; i++) {
            client.post().uri("/internal/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .bodyValue(chatBody(null, "burst-app", "limited-chat"))
                    .exchange()
                    .expectStatus().isOk();
        }

        client.post().uri("/internal/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(chatBody(null, "burst-app", "limited-chat"))
                .exchange()
                .expectStatus().isEqualTo(429)
                .expectHeader().exists("Retry-After")
                .expectBody()
                .jsonPath("$.error.type").isEqualTo("rate_limited")
                .jsonPath("$.error.details.retryable").isEqualTo(true);
    }

    @Test
    @DisplayName("streaming delivers deltas and a terminal chunk carrying usage and cost")
    void streamsWithAccounting() {
        VENDOR.stubFor(post(urlPathEqualTo("/v1/chat/completions"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "text/event-stream")
                        .withBody("""
                                data: {"id":"1","model":"test-model","choices":[{"index":0,"delta":{"content":"str"}}]}

                                data: {"id":"1","model":"test-model","choices":[{"index":0,"delta":{"content":"eamed"},"finish_reason":"stop"}]}

                                data: {"id":"1","model":"test-model","choices":[],"usage":{"prompt_tokens":1000000,"completion_tokens":0}}

                                data: [DONE]

                                """)));

        String events = client.post().uri("/internal/chat/stream")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .bodyValue(chatBody(null, "stream-app"))
                .exchange()
                .expectStatus().isOk()
                .returnResult(String.class)
                .getResponseBody()
                .collectList()
                .block(Duration.ofSeconds(15))
                .stream()
                .reduce("", (a, b) -> a + b);

        assertThat(events).contains("TEXT_DELTA", "str", "eamed");
        // A stream that only emits text leaves every streaming feature invisible to
        // chargeback, which is how "we don't know what streaming costs us" happens.
        assertThat(events).contains("MESSAGE_COMPLETE");
        assertThat(events).contains("totalCost").contains("usage");
    }

    @Test
    @DisplayName("actuator reports the gateway healthy against real infrastructure")
    void reportsHealthy() {
        client.get().uri("/actuator/health")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP");
    }

    // ------------------------------------------------------------- fixtures

    private void stubVendorSuccess(String content, long promptTokens, long completionTokens) {
        VENDOR.stubFor(post(urlPathEqualTo("/v1/chat/completions"))
                .willReturn(aResponse()
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id":"chatcmpl-1","model":"test-model",
                                 "choices":[{"index":0,"message":{"role":"assistant","content":"%s"},
                                             "finish_reason":"stop"}],
                                 "usage":{"prompt_tokens":%d,"completion_tokens":%d}}
                                """.formatted(content, promptTokens, completionTokens))));
    }

    private Map<String, Object> chatBody(String tenantId, String applicationId) {
        return chatBody(tenantId, applicationId, "test-chat");
    }

    private Map<String, Object> chatBody(String tenantId, String applicationId, String profile) {
        Map<String, Object> attribution = tenantId == null
                ? Map.of("applicationId", applicationId)
                : Map.of("applicationId", applicationId, "tenantId", tenantId);

        return Map.of(
                "modelProfile", profile,
                "messages", List.of(Map.of("role", "user",
                        "content", List.of(Map.of("type", "text", "text", "hello")))),
                "attribution", attribution);
    }

    /** A catalog pointing at WireMock, with one unlimited profile and one tightly limited one. */
    @TestConfiguration
    static class StubbedVendorCatalog {

        @Bean
        @Primary
        CatalogSource integrationCatalogSource(
                @org.springframework.beans.factory.annotation.Value("${wiremock.port}") int vendorPort) {

            String baseUrl = "http://localhost:" + vendorPort + "/v1";
            CredentialDescriptor credential = new CredentialDescriptor(
                    "api-key", "literal-test-key", "Authorization", null, Map.of());

            ProviderDeployment open = ProviderDeployment.builder("vendor-open", "openai")
                    .baseUrl(baseUrl).credential(credential).timeout(Duration.ofSeconds(10)).build();

            ProviderDeployment limited = ProviderDeployment.builder("vendor-limited", "openai")
                    .baseUrl(baseUrl).credential(credential).timeout(Duration.ofSeconds(10))
                    .rateLimits(new RateLimits(2, 0, 0))
                    .build();

            ModelCapabilities capabilities = ModelCapabilities.builder()
                    .supports(Capability.CHAT, Capability.STREAMING, Capability.SYSTEM_PROMPT)
                    .contextWindow(128_000).maxOutputTokens(4_096)
                    .build();

            ModelProfile openProfile = new ModelProfile("test-chat", "Unlimited test profile",
                    List.of(new ModelRoute("vendor-open", "test-model", capabilities, 10, 1)),
                    RoutingPolicy.NO_FAILOVER);

            ModelProfile limitedProfile = new ModelProfile("limited-chat", "Rate limited test profile",
                    List.of(new ModelRoute("vendor-limited", "test-model", capabilities, 10, 1)),
                    RoutingPolicy.NO_FAILOVER);

            ModelPrice price = new ModelPrice("openai", "test-model",
                    new BigDecimal("1.00"), new BigDecimal("2.00"), null, null, "USD");

            return () -> new CatalogSource.Snapshot(
                    List.of(open, limited), List.of(openProfile, limitedProfile), List.of(price));
        }
    }
}
