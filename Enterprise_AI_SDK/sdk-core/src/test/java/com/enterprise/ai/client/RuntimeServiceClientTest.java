package com.enterprise.ai.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprise.ai.api.ChatRequest;
import com.enterprise.ai.api.ChatResponse;
import com.enterprise.ai.api.FinishReason;
import com.enterprise.ai.api.exception.BudgetExceededException;
import com.enterprise.ai.config.SDKConfiguration;
import com.enterprise.ai.context.RequestContext;
import com.enterprise.ai.error.ErrorMapper;
import com.enterprise.ai.structured.StructuredOutputBinder;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

class RuntimeServiceClientTest {

    private MockWebServer runtimeService;
    private RuntimeServiceClient client;
    private final ObjectMapper objectMapper = new ObjectMapper();

    record Verdict(String decision, double confidence) {
    }

    @BeforeEach
    void startRuntimeService() throws IOException {
        runtimeService = new MockWebServer();
        runtimeService.start();

        SDKConfiguration configuration = SDKConfiguration.builder()
                .runtimeServiceUrl(runtimeService.url("/").toString())
                .applicationId("test-app")
                .useCase("unit-test")
                .environment("test")
                .region("local")
                .modelProfile("enterprise-chat")
                .build();

        client = new RuntimeServiceClient(
                RestClient.builder().baseUrl(configuration.runtimeServiceUrl()).build(),
                objectMapper,
                new ErrorMapper(objectMapper),
                new StructuredOutputBinder(objectMapper),
                configuration);
    }

    @AfterEach
    void stopRuntimeService() throws IOException {
        runtimeService.shutdown();
    }

    @Test
    @DisplayName("maps a successful response including usage, cost and routing metadata")
    void mapsSuccessfulResponse() throws Exception {
        runtimeService.enqueue(jsonResponse(200, """
                {"content":"Account is healthy.","provider":"anthropic","model":"claude-opus-5",
                 "modelProfile":"enterprise-chat","promptVersion":"v3.1",
                 "usage":{"inputTokens":1200,"outputTokens":300,"cachedInputTokens":800},
                 "cost":{"inputCost":"0.00200000","outputCost":"0.00750000","currency":"USD"},
                 "finishReason":"STOP","cached":false,"evaluationScore":0.93}"""));

        ChatResponse response = client.chat(ChatRequest.of("How is this account?"), context());

        assertThat(response.content()).isEqualTo("Account is healthy.");
        assertThat(response.provider()).isEqualTo("anthropic");
        assertThat(response.model()).isEqualTo("claude-opus-5");
        assertThat(response.promptVersion()).isEqualTo("v3.1");
        assertThat(response.usage().totalTokens()).isEqualTo(1500);
        assertThat(response.usage().billableInputTokens()).isEqualTo(400);
        assertThat(response.cost().totalCost()).isEqualByComparingTo(new BigDecimal("0.00950000"));
        assertThat(response.finishReason()).isEqualTo(FinishReason.STOP);
        assertThat(response.evaluationScore()).isEqualTo(0.93);
        assertThat(response.latency()).isPositive();
    }

    @Test
    @DisplayName("sends the caller's intent and identity in the payload")
    void sendsIntentAndIdentity() throws Exception {
        runtimeService.enqueue(jsonResponse(200, """
                {"content":"ok","cached":false}"""));

        client.chat(ChatRequest.builder()
                .promptId("customer-summary")
                .variable("customerId", "cust-42")
                .modelProfile("cheap-batch")
                .ragTopK(5)
                .tenantId("acme")
                .build(), context());

        RecordedRequest recorded = runtimeService.takeRequest();
        assertThat(recorded.getPath()).isEqualTo("/v1/chat");

        JsonNode payload = objectMapper.readTree(recorded.getBody().readUtf8());
        assertThat(payload.path("promptId").asText()).isEqualTo("customer-summary");
        assertThat(payload.path("variables").path("customerId").asText()).isEqualTo("cust-42");
        assertThat(payload.path("modelProfile").asText()).isEqualTo("cheap-batch");
        assertThat(payload.path("rag").path("enabled").asBoolean()).isTrue();
        assertThat(payload.path("rag").path("topK").asInt()).isEqualTo(5);
        assertThat(payload.path("context").path("applicationId").asText()).isEqualTo("test-app");
        assertThat(payload.path("context").path("tenantId").asText()).isEqualTo("acme");
        // A request that names no vendor must not acquire one on the way out.
        assertThat(payload.has("provider")).isFalse();
    }

    @Test
    @DisplayName("sends a derived schema and binds the structured result")
    void bindsStructuredOutput() throws Exception {
        runtimeService.enqueue(jsonResponse(200, """
                {"content":"{\\"decision\\":\\"approve\\",\\"confidence\\":0.8}",
                 "structured":{"decision":"approve","confidence":0.8},"cached":false}"""));

        ChatRequest request = ChatRequest.builder()
                .prompt("Decide")
                .responseType(Verdict.class)
                .build();

        ChatResponse response = client.chat(request, context());

        JsonNode payload = objectMapper.readTree(runtimeService.takeRequest().getBody().readUtf8());
        assertThat(payload.path("responseSchema").path("properties").path("decision").path("type").asText())
                .isEqualTo("string");

        Verdict verdict = response.structuredAs(Verdict.class);
        assertThat(verdict.decision()).isEqualTo("approve");
        assertThat(verdict.confidence()).isEqualTo(0.8);
    }

    @Test
    @DisplayName("a cached response is reported as such rather than as a fresh generation")
    void reportsCacheHits() {
        runtimeService.enqueue(jsonResponse(200, """
                {"content":"cached answer","cached":true,
                 "usage":{"inputTokens":0,"outputTokens":0,"cachedInputTokens":0}}"""));

        ChatResponse response = client.chat(ChatRequest.of("repeat question"), context());

        assertThat(response.fromCache()).isTrue();
        assertThat(response.finishReason()).isEqualTo(FinishReason.CACHED);
    }

    @Test
    @DisplayName("translates a platform error body into the matching typed exception")
    void translatesErrors() {
        runtimeService.enqueue(jsonResponse(402, """
                {"error":{"type":"budget_exceeded","message":"cap reached",
                 "details":{"scope":"tenant:acme","spent":"10.00","limit":"9.00"}}}"""));

        assertThatThrownBy(() -> client.chat(ChatRequest.of("anything"), context()))
                .isInstanceOf(BudgetExceededException.class);
    }

    @Test
    @DisplayName("an unparseable response is a deploy-skew bug, not a transient one")
    void doesNotRetryMalformedResponses() {
        runtimeService.enqueue(jsonResponse(200, "not json"));

        assertThatThrownBy(() -> client.chat(ChatRequest.of("anything"), context()))
                .isInstanceOf(ErrorMapper.RuntimeServiceException.class)
                .satisfies(thrown -> assertThat(
                        ((ErrorMapper.RuntimeServiceException) thrown).retryable()).isFalse());
    }

    @Test
    @DisplayName("tolerates fields a newer runtime service adds")
    void ignoresUnknownFields() {
        runtimeService.enqueue(jsonResponse(200, """
                {"content":"ok","cached":false,"someFutureField":{"nested":true}}"""));

        assertThat(client.chat(ChatRequest.of("hello"), context()).content()).isEqualTo("ok");
    }

    private MockResponse jsonResponse(int code, String body) {
        return new MockResponse()
                .setResponseCode(code)
                .setHeader("Content-Type", "application/json")
                .setBody(body);
    }

    private RequestContext context() {
        return RequestContext.builder()
                .applicationId("test-app")
                .useCase("unit-test")
                .environment("test")
                .region("local")
                .tenantId("acme")
                .build();
    }
}
