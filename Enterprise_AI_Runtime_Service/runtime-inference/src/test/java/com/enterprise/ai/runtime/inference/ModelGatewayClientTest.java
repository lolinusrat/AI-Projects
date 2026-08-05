package com.enterprise.ai.runtime.inference;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.exception.InferenceException;
import com.enterprise.ai.runtime.inference.gateway.GatewayProtocol;
import com.enterprise.ai.runtime.inference.gateway.ModelGatewayClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.test.StepVerifier;

/**
 * Exercises the gateway contract over a real HTTP hop.
 *
 * <p>A mocked client would prove the mapping and nothing else. This covers the
 * layer where the interesting failures live: how a JSON error body becomes a
 * typed exception, whether the gateway's retryable verdict survives, and whether
 * server-sent events parse into chunks.
 */
class ModelGatewayClientTest {

    private static WireMockServer gateway;

    private ModelGatewayClient client;

    @BeforeAll
    static void startGateway() {
        gateway = new WireMockServer(WireMockConfiguration.options().dynamicPort());
        gateway.start();
    }

    @AfterAll
    static void stopGateway() {
        gateway.stop();
    }

    @BeforeEach
    void setUp() {
        gateway.resetAll();
        client = new ModelGatewayClient(
                WebClient.builder().baseUrl(gateway.baseUrl()).build(), new ObjectMapper());
    }

    private static GatewayProtocol.InferenceRequest request() {
        return new GatewayProtocol.InferenceRequest("enterprise-chat", "You are careful.",
                List.of(new GatewayProtocol.WireMessage("USER", "Summarise customer cust-42.")),
                4096, 0.2d, null, false, Map.of("ai.request_id", "req-1"));
    }

    @Test
    @DisplayName("a completed call carries usage, cost and the provider the gateway chose")
    void mapsSuccessfulResponse() {
        gateway.stubFor(post(urlEqualTo(GatewayProtocol.CHAT_PATH))
                .withRequestBody(matchingJsonPath("$[?(@.modelProfile == 'enterprise-chat')]"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"content":"The account is in good standing.",
                                 "provider":"anthropic","model":"claude-opus-5",
                                 "finishReason":"STOP",
                                 "usage":{"inputTokens":1200,"outputTokens":300,"cachedInputTokens":800},
                                 "cost":{"inputCost":"0.00200000","outputCost":"0.00750000","currency":"USD"}}
                                """)));

        StepVerifier.create(client.chat(request(), Duration.ofSeconds(5)))
                .assertNext(response -> {
                    assertThat(response.content()).isEqualTo("The account is in good standing.");
                    assertThat(response.provider()).isEqualTo("anthropic");
                    assertThat(response.usage().inputTokens()).isEqualTo(1200);
                    assertThat(response.cost().inputCost()).isEqualTo("0.00200000");
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("the gateway's retryable verdict is honoured, not re-derived from the status")
    void honoursGatewayRetryableVerdict() {
        // A 500 that the gateway says is not worth retrying — it already failed
        // over, and another attempt hits the same unhealthy upstream.
        gateway.stubFor(post(urlEqualTo(GatewayProtocol.CHAT_PATH))
                .willReturn(aResponse().withStatus(500)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"error":{"type":"provider_error","message":"model deprecated",
                                  "provider":"openai","providerStatus":404,"retryable":false}}
                                """)));

        StepVerifier.create(client.chat(request(), Duration.ofSeconds(5)))
                .verifyErrorSatisfies(failure -> {
                    assertThat(failure).isInstanceOf(InferenceException.class);
                    InferenceException inference = (InferenceException) failure;
                    assertThat(inference.retryable()).isFalse();
                    assertThat(inference.details()).containsEntry("provider", "openai");
                    assertThat(inference.details()).containsEntry("providerStatus", 404);
                });
    }

    @Test
    @DisplayName("a non-JSON error body still produces a typed, correctly classified failure")
    void fallsBackToStatusClassification() {
        // A proxy's HTML error page is not an error worth reporting on its own;
        // the status still says what to do.
        gateway.stubFor(post(urlEqualTo(GatewayProtocol.CHAT_PATH))
                .willReturn(aResponse().withStatus(503)
                        .withHeader("Content-Type", "text/html")
                        .withBody("<html><body>Service Unavailable</body></html>")));

        StepVerifier.create(client.chat(request(), Duration.ofSeconds(5)))
                .verifyErrorSatisfies(failure -> {
                    assertThat(failure).isInstanceOf(InferenceException.class);
                    assertThat(((InferenceException) failure).retryable()).isTrue();
                });
    }

    @Test
    @DisplayName("an unreachable gateway is always worth another attempt")
    void treatsUnreachableGatewayAsRetryable() {
        ModelGatewayClient unreachable = new ModelGatewayClient(
                WebClient.builder().baseUrl("http://127.0.0.1:1").build(), new ObjectMapper());

        StepVerifier.create(unreachable.chat(request(), Duration.ofSeconds(2)))
                .verifyErrorSatisfies(failure -> {
                    assertThat(failure).isInstanceOf(InferenceException.class);
                    assertThat(((InferenceException) failure).retryable()).isTrue();
                });
    }

    @Test
    @DisplayName("server-sent events parse into deltas and a terminal event carrying accounting")
    void parsesStream() {
        gateway.stubFor(post(urlEqualTo(GatewayProtocol.STREAM_PATH))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "text/event-stream")
                        .withBody("""
                                data: {"type":"delta","text":"The account "}

                                data: {"type":"delta","text":"is in good standing."}

                                data: {"type":"final","finishReason":"STOP","provider":"anthropic",\
                                "model":"claude-opus-5",\
                                "usage":{"inputTokens":100,"outputTokens":20,"cachedInputTokens":0},\
                                "cost":{"inputCost":"0.001","outputCost":"0.002","currency":"USD"}}

                                data: [DONE]

                                """)));

        StepVerifier.create(client.stream(request()))
                .assertNext(event -> assertThat(event.text()).isEqualTo("The account "))
                .assertNext(event -> assertThat(event.text()).isEqualTo("is in good standing."))
                .assertNext(event -> {
                    assertThat(event.type()).isEqualTo(GatewayProtocol.StreamEvent.TYPE_FINAL);
                    assertThat(event.usage().outputTokens()).isEqualTo(20);
                    assertThat(event.cost().currency()).isEqualTo("USD");
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("a mid-stream error event becomes a typed failure")
    void mapsStreamError() {
        gateway.stubFor(post(urlEqualTo(GatewayProtocol.STREAM_PATH))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "text/event-stream")
                        .withBody("""
                                data: {"type":"delta","text":"partial"}

                                data: {"type":"error","error":{"type":"provider_error",\
                                "message":"upstream closed","provider":"anthropic","retryable":true}}

                                """)));

        StepVerifier.create(client.stream(request()))
                .assertNext(event -> assertThat(event.text()).isEqualTo("partial"))
                .assertNext(event -> {
                    assertThat(event.type()).isEqualTo(GatewayProtocol.StreamEvent.TYPE_ERROR);
                    assertThat(event.error().retryable()).isTrue();
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("unknown fields from a newer gateway do not break an older runtime")
    void toleratesUnknownFields() {
        gateway.stubFor(post(urlEqualTo(GatewayProtocol.CHAT_PATH))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"content":"ok","provider":"anthropic","model":"claude-opus-5",
                                 "finishReason":"STOP","somethingNewTheGatewayAdded":{"nested":true},
                                 "usage":{"inputTokens":1,"outputTokens":1,"cachedInputTokens":0,
                                          "reasoningTokens":42}}
                                """)));

        StepVerifier.create(client.chat(request(), Duration.ofSeconds(5)))
                .assertNext(response -> assertThat(response.content()).isEqualTo("ok"))
                .verifyComplete();
    }

    @Test
    @DisplayName("a health check reports DOWN rather than failing when the gateway cannot be reached")
    void reportsGatewayHealth() {
        gateway.stubFor(com.github.tomakehurst.wiremock.client.WireMock
                .get(urlEqualTo(GatewayProtocol.HEALTH_PATH))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("{\"status\":\"UP\",\"providers\":{\"anthropic\":\"UP\"}}")));

        StepVerifier.create(client.health(Duration.ofSeconds(5)))
                .assertNext(health -> assertThat(health.isHealthy()).isTrue())
                .verifyComplete();

        ModelGatewayClient unreachable = new ModelGatewayClient(
                WebClient.builder().baseUrl("http://127.0.0.1:1").build(), new ObjectMapper());
        StepVerifier.create(unreachable.health(Duration.ofSeconds(2)))
                .assertNext(health -> assertThat(health.isHealthy()).isFalse())
                .verifyComplete();
    }
}
