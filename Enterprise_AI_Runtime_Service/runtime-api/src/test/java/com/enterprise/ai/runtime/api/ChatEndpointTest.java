package com.enterprise.ai.runtime.api;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.security.PlatformHeaders;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.actuate.observability.AutoConfigureObservability;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.reactive.server.WebTestClient;

/**
 * Drives the service over real HTTP, with a stubbed Model Gateway.
 *
 * <p>The assertions are deliberately about the <strong>wire shape</strong>, field
 * name by field name, rather than about a deserialised object. The Enterprise AI
 * SDK is deployed separately and upgrades slowly; a renamed JSON field compiles
 * perfectly here and breaks every application in the estate. These tests are the
 * contract.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureObservability
class ChatEndpointTest {

    private static WireMockServer gateway;

    @Autowired
    private WebTestClient webTestClient;

    @BeforeAll
    static void startGateway() {
        gateway = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        gateway.start();
    }

    @AfterAll
    static void stopGateway() {
        gateway.stop();
    }

    @DynamicPropertySource
    static void gatewayUrl(DynamicPropertyRegistry registry) {
        registry.add("runtime.inference.gateway-url", () -> gateway.baseUrl());
        registry.add("runtime.configuration.environment", () -> "test");
    }

    @BeforeEach
    void setUp() {
        gateway.resetAll();
        webTestClient = webTestClient.mutate()
                .responseTimeout(Duration.ofSeconds(20))
                .build();
    }

    private static void stubGatewaySuccess() {
        gateway.stubFor(post(urlEqualTo("/v1/inference/chat"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"content":"The account is in good standing.",
                                 "provider":"anthropic","model":"claude-opus-5","finishReason":"STOP",
                                 "usage":{"inputTokens":1200,"outputTokens":300,"cachedInputTokens":800},
                                 "cost":{"inputCost":"0.00200000","outputCost":"0.00750000","currency":"USD"}}
                                """)));
    }

    private WebTestClient.RequestBodySpec chatRequest() {
        return webTestClient.post().uri("/v1/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .header(PlatformHeaders.APPLICATION, "retail-dashboard")
                .header(PlatformHeaders.USE_CASE, "customer-summary")
                .header(PlatformHeaders.ENVIRONMENT, "test")
                .header(PlatformHeaders.REGION, "australia")
                .header(PlatformHeaders.TENANT, "acme")
                .header(PlatformHeaders.REQUEST_ID, "req-contract-1");
    }

    @Test
    @DisplayName("the response body carries every field the SDK reads, under its exact name")
    void servesTheSdkContract() {
        stubGatewaySuccess();

        chatRequest()
                .bodyValue("""
                        {"promptId":"customer-summary","variables":{"customerId":"cust-42"},
                         "modelProfile":"enterprise-chat"}
                        """)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.content").isEqualTo("The account is in good standing.")
                .jsonPath("$.provider").isEqualTo("anthropic")
                .jsonPath("$.model").isEqualTo("claude-opus-5")
                .jsonPath("$.modelProfile").isEqualTo("enterprise-chat")
                // The governance field: which approved version actually ran.
                .jsonPath("$.promptVersion").isEqualTo("v3.1")
                .jsonPath("$.finishReason").isEqualTo("STOP")
                .jsonPath("$.cached").isEqualTo(false)
                .jsonPath("$.usage.inputTokens").isEqualTo(1200)
                .jsonPath("$.usage.outputTokens").isEqualTo(300)
                .jsonPath("$.usage.cachedInputTokens").isEqualTo(800)
                // Cost travels as strings so no precision is lost to JSON's
                // double-based number type before it reaches a chargeback ledger.
                .jsonPath("$.cost.inputCost").isEqualTo("0.00200000")
                .jsonPath("$.cost.outputCost").isEqualTo("0.00750000")
                .jsonPath("$.cost.currency").isEqualTo("USD");
    }

    @Test
    @DisplayName("identity headers reach the gateway, so spend stays attributable")
    void propagatesIdentityToTheGateway() {
        stubGatewaySuccess();

        chatRequest()
                .bodyValue("""
                        {"promptId":"customer-summary","variables":{"customerId":"cust-42"}}
                        """)
                .exchange()
                .expectStatus().isOk();

        gateway.verify(postRequestedFor(urlEqualTo("/v1/inference/chat"))
                .withRequestBody(matchingJsonPath("$.attributes[?(@.['ai.application'] == 'retail-dashboard')]"))
                .withRequestBody(matchingJsonPath("$.attributes[?(@.['ai.tenant_id'] == 'acme')]"))
                // The profile, and nothing that names a model or a provider.
                .withRequestBody(matchingJsonPath("$[?(@.modelProfile == 'enterprise-chat')]")));
    }

    @Test
    @DisplayName("a request with neither promptId nor prompt is refused with a usable message")
    void rejectsRequestWithNoInstruction() {
        chatRequest()
                .bodyValue("{}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.error.type").isEqualTo("invalid_request")
                .jsonPath("$.error.details.reasons[0]").value(reason ->
                        assertThat((String) reason).contains("promptId"));
    }

    @Test
    @DisplayName("promptId and prompt together are refused rather than one being guessed")
    void rejectsConflictingInstruction() {
        chatRequest()
                .bodyValue("{\"promptId\":\"customer-summary\",\"prompt\":\"just answer\"}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.error.type").isEqualTo("invalid_request");
    }

    @Test
    @DisplayName("an unknown prompt is a 404 carrying the discriminator the SDK maps on")
    void mapsUnknownPromptToNotFound() {
        chatRequest()
                .bodyValue("{\"promptId\":\"no-such-prompt\"}")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.error.type").isEqualTo("prompt_not_found")
                .jsonPath("$.error.details.promptId").isEqualTo("no-such-prompt");
    }

    @Test
    @DisplayName("a required variable the caller omitted is named in the error")
    void reportsMissingVariables() {
        chatRequest()
                .bodyValue("{\"promptId\":\"customer-summary\"}")
                .exchange()
                .expectStatus().isBadRequest()
                .expectBody()
                .jsonPath("$.error.type").isEqualTo("invalid_request")
                .jsonPath("$.error.details.reasons[0]").value(reason ->
                        assertThat((String) reason).contains("customerId"));
    }

    @Test
    @DisplayName("an unpublished model profile is a policy violation, not a server error")
    void mapsUnknownProfileToForbidden() {
        chatRequest()
                .bodyValue("""
                        {"promptId":"customer-summary","variables":{"customerId":"c-1"},
                         "modelProfile":"no-such-profile"}
                        """)
                .exchange()
                // 4xx, not 5xx: the platform is working exactly as configured, and
                // putting this on the error-rate dashboard would page somebody for it.
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.error.type").isEqualTo("policy_violation");
    }

    @Test
    @DisplayName("a profile that forbids streaming is refused on the streaming endpoint")
    void refusesStreamingForBatchProfile() {
        webTestClient.post().uri("/v1/chat/stream")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .header(PlatformHeaders.APPLICATION, "retail-dashboard")
                .header(PlatformHeaders.ENVIRONMENT, "test")
                .header(PlatformHeaders.REGION, "australia")
                .bodyValue("""
                        {"promptId":"customer-summary","variables":{"customerId":"c-1"},
                         "modelProfile":"cheap-batch"}
                        """)
                .exchange()
                .expectStatus().isForbidden();
    }

    @Test
    @DisplayName("data residency is enforced before the prompt leaves this service")
    void enforcesDataResidency() {
        chatRequest()
                // set(), not header(): header() appends, and the resolver reads the
                // first value — so appending would leave the default region in place.
                .headers(headers -> headers.set(PlatformHeaders.REGION, "us-east"))
                .bodyValue("""
                        {"promptId":"customer-summary","variables":{"customerId":"c-1"},
                         "modelProfile":"sovereign-only"}
                        """)
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.error.type").isEqualTo("policy_violation");

        // Nothing was sent anywhere.
        gateway.verify(0, postRequestedFor(urlEqualTo("/v1/inference/chat")));
    }

    @Test
    @DisplayName("a gateway failure becomes provider_error, which the SDK maps to ProviderException")
    void mapsGatewayFailure() {
        gateway.stubFor(post(urlEqualTo("/v1/inference/chat"))
                .willReturn(aResponse().withStatus(500)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"error":{"type":"provider_error","message":"upstream unavailable",
                                  "provider":"anthropic","retryable":false}}
                                """)));

        chatRequest()
                .bodyValue("{\"promptId\":\"customer-summary\",\"variables\":{\"customerId\":\"c-1\"}}")
                .exchange()
                .expectStatus().isEqualTo(502)
                .expectBody()
                .jsonPath("$.error.type").isEqualTo("provider_error")
                .jsonPath("$.error.details.provider").isEqualTo("anthropic")
                .jsonPath("$.error.details.retryable").isEqualTo(false);
    }

    @Test
    @DisplayName("the stream emits SSE deltas and a final event carrying usage and cost")
    void streamsServerSentEvents() {
        gateway.stubFor(post(urlEqualTo("/v1/inference/stream"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "text/event-stream")
                        .withBody("""
                                data: {"type":"delta","text":"The account "}

                                data: {"type":"delta","text":"is in good standing."}

                                data: {"type":"final","finishReason":"STOP","provider":"anthropic",\
                                "model":"claude-opus-5",\
                                "usage":{"inputTokens":1200,"outputTokens":300,"cachedInputTokens":800},\
                                "cost":{"inputCost":"0.002","outputCost":"0.0075","currency":"USD"}}

                                """)));

        List<String> events = webTestClient.post().uri("/v1/chat/stream")
                .contentType(MediaType.APPLICATION_JSON)
                .accept(MediaType.TEXT_EVENT_STREAM)
                .header(PlatformHeaders.APPLICATION, "retail-dashboard")
                .header(PlatformHeaders.ENVIRONMENT, "test")
                .header(PlatformHeaders.REGION, "australia")
                .bodyValue("""
                        {"promptId":"customer-summary","variables":{"customerId":"cust-42"}}
                        """)
                .exchange()
                .expectStatus().isOk()
                .expectHeader().contentTypeCompatibleWith(MediaType.TEXT_EVENT_STREAM)
                .returnResult(String.class)
                .getResponseBody()
                .collectList()
                .block(Duration.ofSeconds(20));

        assertThat(events).isNotNull();
        assertThat(events).anySatisfy(event ->
                assertThat(event).contains("\"type\":\"delta\"").contains("The account "));

        // Every stream that completes normally ends with usage and cost, so a
        // streamed call is metered exactly like a blocking one.
        assertThat(events).anySatisfy(event -> assertThat(event)
                .contains("\"type\":\"final\"")
                .contains("\"inputTokens\":1200")
                .contains("\"inputCost\":\"0.002\""));

        assertThat(events).last().satisfies(event -> assertThat(event).isEqualTo("[DONE]"));
    }

    @Test
    @DisplayName("health is unauthenticated and dependency-free; readiness reports its checks")
    void exposesProbes() {
        webTestClient.get().uri("/v1/health").exchange()
                .expectStatus().isOk()
                .expectBody().jsonPath("$.status").isEqualTo("UP");

        gateway.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlEqualTo("/v1/health"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"status\":\"UP\"}")));

        webTestClient.get().uri("/v1/ready").exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.status").isEqualTo("UP")
                .jsonPath("$.checks.configuration").isEqualTo("UP")
                .jsonPath("$.checks.modelGateway").isEqualTo("UP");
    }

    @Test
    @DisplayName("readiness reports DOWN when the gateway cannot be reached")
    void reportsNotReadyWhenGatewayIsDown() {
        gateway.stubFor(com.github.tomakehurst.wiremock.client.WireMock.get(urlEqualTo("/v1/health"))
                .willReturn(aResponse().withStatus(503)));

        webTestClient.get().uri("/v1/ready").exchange()
                .expectStatus().isEqualTo(503)
                .expectBody().jsonPath("$.checks.modelGateway").isEqualTo("DOWN");
    }

    @Test
    @DisplayName("metrics are exposed for scraping")
    void exposesMetrics() {
        webTestClient.get().uri("/v1/metrics").exchange()
                .expectStatus().isOk()
                .expectBody(String.class).value(body ->
                        assertThat(body).contains("# HELP"));
    }
}
