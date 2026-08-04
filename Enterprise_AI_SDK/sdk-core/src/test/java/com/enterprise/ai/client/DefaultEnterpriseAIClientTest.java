package com.enterprise.ai.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprise.ai.api.ChatRequest;
import com.enterprise.ai.api.ChatResponse;
import com.enterprise.ai.api.EnterpriseAIClient;
import com.enterprise.ai.api.exception.BudgetExceededException;
import com.enterprise.ai.config.SDKConfiguration;
import com.enterprise.ai.error.ErrorMapper;
import com.enterprise.ai.observability.AIMetrics;
import com.enterprise.ai.resilience.RetryPolicy;
import com.enterprise.ai.structured.StructuredOutputBinder;
import com.enterprise.ai.tracing.TracingInterceptor;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.io.IOException;
import java.time.Duration;
import java.util.Map;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class DefaultEnterpriseAIClientTest {

    private MockWebServer runtimeService;
    private EnterpriseAIClient client;
    private SimpleMeterRegistry meterRegistry;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() throws IOException {
        runtimeService = new MockWebServer();
        runtimeService.start();

        SDKConfiguration configuration = SDKConfiguration.builder()
                .runtimeServiceUrl(runtimeService.url("/").toString())
                .applicationId("retail-customer-service")
                .useCase("customer-summary")
                .environment("test")
                .region("australia")
                .modelProfile("enterprise-chat")
                .maxAttempts(2)
                .initialBackoff(Duration.ofMillis(1))
                .circuitBreakerEnabled(false)
                .defaultTags(Map.of("business-unit", "retail"))
                .build();

        RestClient restClient = RestClient.builder()
                .baseUrl(configuration.runtimeServiceUrl())
                .requestInterceptor(new TracingInterceptor())
                .build();

        ErrorMapper errorMapper = new ErrorMapper(objectMapper);
        StructuredOutputBinder binder = new StructuredOutputBinder(objectMapper);
        meterRegistry = new SimpleMeterRegistry();

        client = new DefaultEnterpriseAIClient(
                new RuntimeServiceClient(restClient, objectMapper, errorMapper, binder, configuration),
                new StreamingClient(restClient, objectMapper, errorMapper, binder, configuration),
                new RetryPolicy(configuration),
                configuration,
                new AIMetrics(meterRegistry));
    }

    @AfterEach
    void tearDown() throws IOException {
        runtimeService.shutdown();
    }

    @Test
    @DisplayName("stamps platform identity onto the outbound call without the caller doing anything")
    void propagatesIdentity() throws Exception {
        runtimeService.enqueue(success());

        client.chat(ChatRequest.builder()
                .prompt("Summarise the account")
                .userId("u-1")
                .tenantId("acme")
                .build());

        RecordedRequest recorded = runtimeService.takeRequest();
        assertThat(recorded.getHeader(TracingInterceptor.HEADER_APPLICATION))
                .isEqualTo("retail-customer-service");
        assertThat(recorded.getHeader(TracingInterceptor.HEADER_USE_CASE)).isEqualTo("customer-summary");
        assertThat(recorded.getHeader(TracingInterceptor.HEADER_ENVIRONMENT)).isEqualTo("test");
        assertThat(recorded.getHeader(TracingInterceptor.HEADER_REGION)).isEqualTo("australia");
        assertThat(recorded.getHeader(TracingInterceptor.HEADER_TENANT)).isEqualTo("acme");
        assertThat(recorded.getHeader(TracingInterceptor.HEADER_USER)).isEqualTo("u-1");
        assertThat(recorded.getHeader(TracingInterceptor.HEADER_REQUEST_ID)).isNotBlank();
        // Keeps the AI call inside whatever trace the caller is already part of.
        assertThat(recorded.getHeader(TracingInterceptor.TRACEPARENT)).matches("00-[0-9a-f]{32}-[0-9a-f]{16}-01");

        JsonNode payload = objectMapper.readTree(recorded.getBody().readUtf8());
        assertThat(payload.path("context").path("tags").path("business-unit").asText()).isEqualTo("retail");
    }

    @Test
    @DisplayName("a per-request use case overrides the application default")
    void overridesUseCasePerRequest() throws Exception {
        runtimeService.enqueue(success());

        client.chat(ChatRequest.builder().prompt("x").useCase("fraud-review").build());

        assertThat(runtimeService.takeRequest().getHeader(TracingInterceptor.HEADER_USE_CASE))
                .isEqualTo("fraud-review");
    }

    @Test
    @DisplayName("records cost and token meters on success")
    void recordsSuccessMetrics() {
        runtimeService.enqueue(success());

        ChatResponse response = client.chat("Summarise the account");

        assertThat(response.content()).isEqualTo("All good.");
        assertThat(meterRegistry.find(AIMetrics.REQUEST_COUNTER).tag("outcome", "success").counter().count())
                .isEqualTo(1.0d);
        assertThat(meterRegistry.find(AIMetrics.TOKEN_COUNTER).tag("direction", "input").counter().count())
                .isEqualTo(100.0d);
        assertThat(meterRegistry.find(AIMetrics.COST_SUMMARY).summary().totalAmount())
                .isEqualTo(0.003d);
    }

    @Test
    @DisplayName("counts failures instead of leaving a suspiciously perfect success rate")
    void recordsFailureMetrics() {
        runtimeService.enqueue(new MockResponse()
                .setResponseCode(402)
                .setHeader("Content-Type", "application/json")
                .setBody("""
                        {"error":{"type":"budget_exceeded","message":"cap reached",
                         "details":{"scope":"tenant:acme","spent":"5","limit":"4"}}}"""));

        assertThatThrownBy(() -> client.chat("anything")).isInstanceOf(BudgetExceededException.class);

        assertThat(meterRegistry.find(AIMetrics.REQUEST_COUNTER)
                .tag("outcome", "failure")
                .tag("error", "BudgetExceededException")
                .counter().count()).isEqualTo(1.0d);
    }

    @Test
    @DisplayName("does not send a policy-rejected request a second time")
    void doesNotRetryPolicyRejections() throws Exception {
        runtimeService.enqueue(new MockResponse()
                .setResponseCode(402)
                .setHeader("Content-Type", "application/json")
                .setBody("""
                        {"error":{"type":"budget_exceeded","message":"cap reached",
                         "details":{"scope":"tenant:acme","spent":"5","limit":"4"}}}"""));

        assertThatThrownBy(() -> client.chat("anything")).isInstanceOf(BudgetExceededException.class);

        assertThat(runtimeService.getRequestCount()).isEqualTo(1);
    }

    @Test
    @DisplayName("retries a transient runtime service failure")
    void retriesTransientFailures() {
        runtimeService.enqueue(new MockResponse().setResponseCode(503).setBody("unavailable"));
        runtimeService.enqueue(success());

        assertThat(client.chat("Summarise the account").content()).isEqualTo("All good.");
        assertThat(runtimeService.getRequestCount()).isEqualTo(2);
    }

    @Test
    @DisplayName("streaming records the same meters as a blocking call")
    void streamingIsMeteredLikeBlocking() {
        runtimeService.enqueue(new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody("""
                        data: {"type":"delta","text":"All good."}

                        data: {"type":"final","finishReason":"STOP",\
                        "usage":{"inputTokens":100,"outputTokens":50,"cachedInputTokens":0},\
                        "cost":{"inputCost":"0.00100000","outputCost":"0.00200000","currency":"USD"}}

                        """));

        String streamed = client.stream(ChatRequest.of("Summarise the account"))
                .map(chunk -> chunk.text())
                .reduce("", String::concat)
                .block();

        assertThat(streamed).isEqualTo("All good.");
        assertThat(meterRegistry.find(AIMetrics.COST_SUMMARY).summary().totalAmount()).isEqualTo(0.003d);
    }

    private MockResponse success() {
        return new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "application/json")
                .setBody("""
                        {"content":"All good.","provider":"anthropic","model":"claude-opus-5",
                         "modelProfile":"enterprise-chat","finishReason":"STOP","cached":false,
                         "usage":{"inputTokens":100,"outputTokens":50,"cachedInputTokens":0},
                         "cost":{"inputCost":"0.00100000","outputCost":"0.00200000","currency":"USD"}}""");
    }
}
