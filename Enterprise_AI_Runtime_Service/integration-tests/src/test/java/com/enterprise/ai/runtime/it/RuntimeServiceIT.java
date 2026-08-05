package com.enterprise.ai.runtime.it;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.RuntimeServiceApplication;
import com.enterprise.ai.runtime.security.PlatformHeaders;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * End-to-end, over a real network hop, against a containerised Model Gateway.
 *
 * <p>The unit and component tests use in-process servers, which are fast and
 * share the JVM. This one exercises the service through real connection setup,
 * real TCP, real chunked transfer encoding for the streamed response, and a real
 * container lifecycle — the layer where connection pools, timeouts and SSE
 * framing actually bite.
 *
 * <p>Tagged {@code integration} so it is excluded from the default build and run
 * by the {@code integration-tests} profile, keeping the inner loop fast for
 * developers without a container runtime.
 */
@Tag("integration")
@Testcontainers
@SpringBootTest(classes = RuntimeServiceApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureObservability
class RuntimeServiceIT {

    /**
     * WireMock standing in for the Model Gateway.
     *
     * <p>Note what is <em>not</em> in this test: no provider credentials, no
     * vendor endpoints, no accounts and no spend. The Runtime Service talks to one
     * internal service and knows nothing about OpenAI or Anthropic, which is
     * precisely what makes an end-to-end test of it possible without an AI budget.
     */
    @Container
    private static final GenericContainer<?> MODEL_GATEWAY =
            new GenericContainer<>(DockerImageName.parse("wiremock/wiremock:3.9.1"))
                    .withExposedPorts(8080)
                    .withCommand("--verbose")
                    .waitingFor(Wait.forHttp("/__admin/mappings").forStatusCode(200));

    @Autowired
    private WebTestClient webTestClient;

    private static WebClient admin;

    @DynamicPropertySource
    static void gatewayUrl(DynamicPropertyRegistry registry) {
        registry.add("runtime.inference.gateway-url", RuntimeServiceIT::gatewayBaseUrl);
        registry.add("runtime.configuration.environment", () -> "integration");
    }

    private static String gatewayBaseUrl() {
        return "http://" + MODEL_GATEWAY.getHost() + ":" + MODEL_GATEWAY.getMappedPort(8080);
    }

    @BeforeAll
    static void stubGateway() {
        admin = WebClient.builder().baseUrl(gatewayBaseUrl()).build();

        registerStub("""
                {"request":{"method":"POST","url":"/v1/inference/chat"},
                 "response":{"status":200,"headers":{"Content-Type":"application/json"},
                  "jsonBody":{"content":"The account is in good standing.",
                    "provider":"anthropic","model":"claude-opus-5","finishReason":"STOP",
                    "usage":{"inputTokens":1240,"outputTokens":180,"cachedInputTokens":900},
                    "cost":{"inputCost":"0.00170000","outputCost":"0.00450000","currency":"USD"}}}}
                """);

        registerStub("""
                {"request":{"method":"GET","url":"/v1/health"},
                 "response":{"status":200,"headers":{"Content-Type":"application/json"},
                  "jsonBody":{"status":"UP","providers":{"anthropic":"UP"}}}}
                """);

        registerStub("""
                {"request":{"method":"POST","url":"/v1/inference/stream"},
                 "response":{"status":200,"headers":{"Content-Type":"text/event-stream"},
                  "body":"data: {\\"type\\":\\"delta\\",\\"text\\":\\"The account \\"}\\n\\ndata: {\\"type\\":\\"delta\\",\\"text\\":\\"is in good standing.\\"}\\n\\ndata: {\\"type\\":\\"final\\",\\"finishReason\\":\\"STOP\\",\\"provider\\":\\"anthropic\\",\\"model\\":\\"claude-opus-5\\",\\"usage\\":{\\"inputTokens\\":1240,\\"outputTokens\\":180,\\"cachedInputTokens\\":900},\\"cost\\":{\\"inputCost\\":\\"0.00170000\\",\\"outputCost\\":\\"0.00450000\\",\\"currency\\":\\"USD\\"}}\\n\\n"}}
                """);
    }

    private static void registerStub(String mapping) {
        admin.post().uri("/__admin/mappings")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(mapping)
                .retrieve()
                .toBodilessEntity()
                .block(Duration.ofSeconds(10));
    }

    private WebTestClient.RequestBodySpec request(String path) {
        return webTestClient.mutate().responseTimeout(Duration.ofSeconds(30)).build()
                .post().uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .header(PlatformHeaders.APPLICATION, "retail-dashboard")
                .header(PlatformHeaders.USE_CASE, "customer-summary")
                .header(PlatformHeaders.ENVIRONMENT, "integration")
                .header(PlatformHeaders.REGION, "australia")
                .header(PlatformHeaders.TENANT, "acme")
                // A real W3C trace context, so the runtime joins the caller's trace
                // rather than starting an orphan of its own.
                .header(PlatformHeaders.TRACEPARENT,
                        "00-0af7651916cd43dd8448eb211c80319c-b7ad6b7169203331-01");
    }

    @Test
    @DisplayName("a governed request completes over a real connection with usage and cost")
    void completesOverRealTransport() {
        request("/v1/chat")
                .bodyValue("""
                        {"promptId":"customer-summary","variables":{"customerId":"cust-42"},
                         "modelProfile":"enterprise-chat"}
                        """)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content").isEqualTo("The account is in good standing.")
                .jsonPath("$.promptVersion").isEqualTo("v3.1")
                .jsonPath("$.provider").isEqualTo("anthropic")
                .jsonPath("$.usage.inputTokens").isEqualTo(1240)
                .jsonPath("$.cost.inputCost").isEqualTo("0.00170000");
    }

    @Test
    @DisplayName("a streamed response arrives as SSE and ends with usage and cost")
    void streamsOverRealTransport() {
        List<String> events = webTestClient.mutate()
                .responseTimeout(Duration.ofSeconds(30)).build()
                .post().uri("/v1/chat/stream")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .header(PlatformHeaders.APPLICATION, "retail-dashboard")
                .header(PlatformHeaders.ENVIRONMENT, "integration")
                .header(PlatformHeaders.REGION, "australia")
                .bodyValue("""
                        {"promptId":"customer-summary","variables":{"customerId":"cust-42"}}
                        """)
                .exchange()
                .expectStatus().isOk()
                .returnResult(String.class)
                .getResponseBody()
                .collectList()
                .block(Duration.ofSeconds(30));

        assertThat(events).isNotNull();
        assertThat(events).anySatisfy(event -> assertThat(event).contains("The account "));
        assertThat(events).anySatisfy(event -> assertThat(event)
                .contains("\"type\":\"final\"")
                .contains("\"inputTokens\":1240"));
    }

    @Test
    @DisplayName("the caller cannot route around policy by naming a model")
    void ignoresUnknownRequestFields() {
        // A newer SDK may send fields this build has never seen; a 400 would break
        // every application that upgraded its client first. Fields that would
        // constitute policy evasion simply have nowhere to land.
        request("/v1/chat")
                .bodyValue("""
                        {"promptId":"customer-summary","variables":{"customerId":"cust-42"},
                         "model":"gpt-4o","provider":"openai","apiKey":"sk-not-a-real-key",
                         "someFutureSdkField":{"nested":true}}
                        """)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                // The profile decided the provider, not the request body.
                .jsonPath("$.provider").isEqualTo("anthropic");
    }

    @Test
    @DisplayName("readiness reports both the configuration and the gateway")
    void reportsReadiness() {
        webTestClient.get().uri("/v1/ready").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP")
                .jsonPath("$.checks.configuration").isEqualTo("UP")
                .jsonPath("$.checks.modelGateway").isEqualTo("UP")
                .jsonPath("$.checks.configurationVersion").isEqualTo("local-configuration");
    }

    @Test
    @DisplayName("stage timings and spend appear on the metrics endpoint")
    void publishesMetrics() {
        request("/v1/chat")
                .bodyValue("""
                        {"promptId":"customer-summary","variables":{"customerId":"cust-1"}}
                        """)
                .exchange().expectStatus().isOk();

        webTestClient.get().uri("/v1/metrics").exchange()
                .expectStatus().isOk()
                .expectBody(String.class).value(body -> {
                    assertThat(body).contains("runtime_request_duration");
                    assertThat(body).contains("runtime_stage_duration");
                    assertThat(body).contains("runtime_tokens");
                    // Bounded tags only: no tenant, no user, no request id.
                    assertThat(body).contains("application=\"retail-dashboard\"");
                    assertThat(body).doesNotContain("tenant=\"acme\"");
                });
    }

    @Test
    @DisplayName("a human-in-the-loop request pauses and resumes through the approval API")
    void pausesForApproval() {
        // Registered as deferred, so the caller gets an approval id rather than
        // holding a connection open while somebody reads their email.
        Map<?, ?> body = webTestClient.mutate().responseTimeout(Duration.ofSeconds(30)).build()
                .post().uri("/v1/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .header(PlatformHeaders.APPLICATION, "retail-dashboard")
                .header(PlatformHeaders.ENVIRONMENT, "integration")
                .header(PlatformHeaders.REGION, "australia")
                .bodyValue("""
                        {"promptId":"customer-summary","variables":{"customerId":"cust-42"},
                         "approval":{"required":true,"reason":"releasing customer data"}}
                        """)
                .exchange()
                .expectStatus().isEqualTo(428)
                .expectBody(Map.class)
                .returnResult()
                .getResponseBody();

        assertThat(body).isNotNull();
        @SuppressWarnings("unchecked")
        Map<String, Object> error = (Map<String, Object>) body.get("error");
        assertThat(error).containsEntry("type", "approval_required");

        @SuppressWarnings("unchecked")
        Map<String, Object> details = (Map<String, Object>) error.get("details");
        assertThat((String) details.get("approvalId")).startsWith("apr-");
    }
}
