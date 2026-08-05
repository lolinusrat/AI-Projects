package com.enterprise.ai.runtime.inference;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.matchingJsonPath;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.InferenceException;
import com.enterprise.ai.runtime.common.model.ChatInvocation;
import com.enterprise.ai.runtime.common.model.StreamChunk;
import com.enterprise.ai.runtime.common.policy.RoutingPolicy;
import com.enterprise.ai.runtime.common.testing.RuntimeFixtures;
import com.enterprise.ai.runtime.inference.gateway.GatewayMapper;
import com.enterprise.ai.runtime.inference.gateway.GatewayProtocol;
import com.enterprise.ai.runtime.inference.gateway.ModelGatewayClient;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.tomakehurst.wiremock.WireMockServer;
import com.github.tomakehurst.wiremock.core.WireMockConfiguration;
import io.github.resilience4j.circuitbreaker.CircuitBreakerConfig;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import java.time.Duration;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.test.StepVerifier;

class DefaultInferenceExecutorTest {

    private static WireMockServer gateway;

    private DefaultInferenceExecutor executor;
    private RuntimeInferenceProperties properties;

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
        properties = new RuntimeInferenceProperties();
        properties.setInitialBackoff(Duration.ofMillis(10));

        ModelGatewayClient client = new ModelGatewayClient(
                WebClient.builder().baseUrl(gateway.baseUrl()).build(), new ObjectMapper());

        // Breaker effectively disabled so retry behaviour is observed in isolation.
        CircuitBreakerRegistry breakers = CircuitBreakerRegistry.of(CircuitBreakerConfig.custom()
                .failureRateThreshold(100.0f)
                .slidingWindowSize(1000)
                .minimumNumberOfCalls(1000)
                .build());

        executor = new DefaultInferenceExecutor(client, new GatewayMapper(), breakers, properties);
    }

    private static ExecutionContext contextWith(RoutingPolicy routing) {
        return RuntimeFixtures.preparedContext(RuntimeFixtures.invocation(),
                RuntimeFixtures.policiesWith(routing), false);
    }

    private static void stubSuccess() {
        gateway.stubFor(post(urlEqualTo(GatewayProtocol.CHAT_PATH))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"content":"ok","provider":"anthropic","model":"claude-opus-5",
                                 "finishReason":"STOP",
                                 "usage":{"inputTokens":10,"outputTokens":5,"cachedInputTokens":0},
                                 "cost":{"inputCost":"0.01","outputCost":"0.02","currency":"USD"}}
                                """)));
    }

    @Test
    @DisplayName("usage and cost are recorded on the context, not left for the caller to collect")
    void recordsAccountingOnTheContext() {
        stubSuccess();
        ExecutionContext context = contextWith(RoutingPolicy.defaultFor("enterprise-chat"));

        StepVerifier.create(executor.execute(context))
                .assertNext(result -> assertThat(result.content()).isEqualTo("ok"))
                .verifyComplete();

        assertThat(context.tokenUsage().totalTokens()).isEqualTo(15);
        assertThat(context.cost().totalCost()).isEqualByComparingTo("0.03");
        assertThat(context.metadata()).containsEntry("provider", "anthropic");
    }

    @Test
    @DisplayName("a policy refusal from the gateway is never retried")
    void doesNotRetryNonRetryableFailures() {
        // Retrying a refusal multiplies load during exactly the incident that
        // produced it, and the answer will be identical every time.
        gateway.stubFor(post(urlEqualTo(GatewayProtocol.CHAT_PATH))
                .willReturn(aResponse().withStatus(400)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"error":{"type":"provider_error","message":"context too long",
                                  "provider":"anthropic","retryable":false}}
                                """)));

        StepVerifier.create(executor.execute(
                        contextWith(new RoutingPolicy("enterprise-chat", null,
                                Duration.ofSeconds(5), 3, true))))
                .verifyError(InferenceException.class);

        gateway.verify(1, postRequestedFor(urlEqualTo(GatewayProtocol.CHAT_PATH)));
    }

    @Test
    @DisplayName("a retryable failure is retried up to the routing policy's attempt count")
    void retriesRetryableFailures() {
        gateway.stubFor(post(urlEqualTo(GatewayProtocol.CHAT_PATH))
                .willReturn(aResponse().withStatus(503)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"error":{"type":"provider_error","message":"overloaded",
                                  "provider":"anthropic","retryable":true}}
                                """)));

        StepVerifier.create(executor.execute(
                        contextWith(new RoutingPolicy("enterprise-chat", null,
                                Duration.ofSeconds(5), 3, true))))
                .verifyError(InferenceException.class);

        gateway.verify(3, postRequestedFor(urlEqualTo(GatewayProtocol.CHAT_PATH)));
    }

    @Test
    @DisplayName("routing falls back to another profile, which is a business decision the gateway cannot make")
    void fallsBackToAnotherProfile() {
        gateway.stubFor(post(urlEqualTo(GatewayProtocol.CHAT_PATH))
                .withRequestBody(matchingJsonPath("$[?(@.modelProfile == 'enterprise-chat')]"))
                .willReturn(aResponse().withStatus(503)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"error":{"type":"provider_error","message":"overloaded",
                                  "provider":"anthropic","retryable":true}}
                                """)));

        gateway.stubFor(post(urlEqualTo(GatewayProtocol.CHAT_PATH))
                .withRequestBody(matchingJsonPath("$[?(@.modelProfile == 'cheap-batch')]"))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"content":"fallback answer","provider":"openai","model":"gpt",
                                 "finishReason":"STOP",
                                 "usage":{"inputTokens":1,"outputTokens":1,"cachedInputTokens":0},
                                 "cost":{"inputCost":"0","outputCost":"0","currency":"USD"}}
                                """)));

        ExecutionContext context = contextWith(new RoutingPolicy("enterprise-chat", "cheap-batch",
                Duration.ofSeconds(5), 1, true));

        StepVerifier.create(executor.execute(context))
                .assertNext(result -> assertThat(result.content()).isEqualTo("fallback answer"))
                .verifyComplete();

        assertThat(context.metadata()).containsEntry("routing.fallback", "cheap-batch");
    }

    @Test
    @DisplayName("the profile's ceilings are applied to the outbound request, not trusted from the caller")
    void clampsToProfileCeilings() {
        stubSuccess();

        ChatInvocation greedy = ChatInvocation.builder()
                .promptId("customer-summary")
                .maxOutputTokens(1_000_000)
                .temperature(1.9d)
                .build();

        executor.execute(RuntimeFixtures.preparedContext(greedy, RuntimeFixtures.policies(), false))
                .block();

        gateway.verify(postRequestedFor(urlEqualTo(GatewayProtocol.CHAT_PATH))
                .withRequestBody(matchingJsonPath("$[?(@.maxOutputTokens == 4096)]"))
                .withRequestBody(matchingJsonPath("$[?(@.temperature == 1.0)]")));
    }

    @Test
    @DisplayName("a stream is retried before its first chunk, so no text is replayed")
    void retriesStreamOnlyBeforeDelivery() {
        gateway.stubFor(post(urlEqualTo(GatewayProtocol.STREAM_PATH))
                .inScenario("stream-retry").whenScenarioStateIs("Started")
                .willReturn(aResponse().withStatus(503)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"error":{"type":"provider_error","message":"overloaded",
                                  "provider":"anthropic","retryable":true}}
                                """))
                .willSetStateTo("recovered"));

        gateway.stubFor(post(urlEqualTo(GatewayProtocol.STREAM_PATH))
                .inScenario("stream-retry").whenScenarioStateIs("recovered")
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "text/event-stream")
                        .withBody("""
                                data: {"type":"delta","text":"hello"}

                                data: {"type":"final","finishReason":"STOP",\
                                "usage":{"inputTokens":1,"outputTokens":1,"cachedInputTokens":0},\
                                "cost":{"inputCost":"0","outputCost":"0","currency":"USD"}}

                                """)));

        ExecutionContext context = RuntimeFixtures.preparedContext(RuntimeFixtures.invocation(),
                RuntimeFixtures.policiesWith(new RoutingPolicy("enterprise-chat", null,
                        Duration.ofSeconds(5), 2, true)), true);

        StepVerifier.create(executor.stream(context))
                .assertNext(chunk -> assertThat(((StreamChunk.Delta) chunk).text()).isEqualTo("hello"))
                .assertNext(chunk -> assertThat(chunk).isInstanceOf(StreamChunk.Terminal.class))
                .verifyComplete();
    }

    @Test
    @DisplayName("the terminal chunk meters a streamed call exactly like a blocking one")
    void metersStreamedCalls() {
        gateway.stubFor(post(urlEqualTo(GatewayProtocol.STREAM_PATH))
                .willReturn(aResponse().withStatus(200)
                        .withHeader("Content-Type", "text/event-stream")
                        .withBody("""
                                data: {"type":"delta","text":"hi"}

                                data: {"type":"final","finishReason":"STOP","provider":"anthropic",\
                                "model":"claude-opus-5",\
                                "usage":{"inputTokens":40,"outputTokens":8,"cachedInputTokens":10},\
                                "cost":{"inputCost":"0.004","outputCost":"0.008","currency":"USD"}}

                                """)));

        ExecutionContext context = RuntimeFixtures.preparedContext(RuntimeFixtures.invocation(),
                RuntimeFixtures.policies(), true);

        StepVerifier.create(executor.stream(context))
                .expectNextCount(2)
                .verifyComplete();

        // Without this, every streaming feature is invisible to chargeback.
        assertThat(context.tokenUsage().totalTokens()).isEqualTo(48);
        assertThat(context.cost().totalCost()).isEqualByComparingTo("0.012");
    }
}
