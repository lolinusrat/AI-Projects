package com.enterprise.ai.client;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprise.ai.api.ChatRequest;
import com.enterprise.ai.api.ChatResponse;
import com.enterprise.ai.api.EnterpriseAIClient;
import com.enterprise.ai.api.exception.BudgetExceededException;
import com.enterprise.ai.auth.ApiKeyCredentialProvider;
import com.enterprise.ai.auth.AuthenticationInterceptor;
import com.enterprise.ai.config.SDKConfiguration;
import com.enterprise.ai.error.ErrorMapper;
import com.enterprise.ai.observability.AIMetrics;
import com.enterprise.ai.resilience.RetryPolicy;
import com.enterprise.ai.structured.StructuredOutputBinder;
import com.enterprise.ai.tracing.TracingInterceptor;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.time.Duration;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;

/**
 * End-to-end test against a real HTTP server in a container standing in for the
 * Enterprise AI Runtime Service.
 *
 * <p>The unit tests use an in-process mock server, which is fast but shares the
 * JVM. This one exercises the SDK over a genuine network hop, through the real
 * JDK HTTP client, with real connection setup and real headers — the layer where
 * TLS settings, timeouts and interceptor ordering actually bite.
 *
 * <p>Tagged {@code integration} so it is excluded from the default build and run
 * by the {@code integration-tests} profile, which keeps the inner loop fast for
 * developers without a container runtime.
 */
@Tag("integration")
@Testcontainers
class RuntimeServiceContainerIT {

    private static final String API_KEY = "test-platform-key";

    @Container
    private static final GenericContainer<?> RUNTIME_SERVICE =
            new GenericContainer<>(DockerImageName.parse("wiremock/wiremock:3.9.1"))
                    .withExposedPorts(8080)
                    .withCommand("--verbose")
                    .waitingFor(Wait.forHttp("/__admin/mappings").forStatusCode(200));

    private static EnterpriseAIClient client;
    private static RestClient adminClient;

    @BeforeAll
    static void configure() {
        String baseUrl = "http://" + RUNTIME_SERVICE.getHost() + ":" + RUNTIME_SERVICE.getMappedPort(8080);

        adminClient = RestClient.builder().baseUrl(baseUrl).build();
        stubSuccess();
        stubBudgetRejection();

        SDKConfiguration configuration = SDKConfiguration.builder()
                .runtimeServiceUrl(baseUrl)
                .applicationId("retail-customer-service")
                .useCase("customer-summary")
                .environment("integration")
                .region("australia")
                .modelProfile("enterprise-chat")
                .maxAttempts(2)
                .initialBackoff(Duration.ofMillis(10))
                .circuitBreakerEnabled(false)
                .build();

        ObjectMapper objectMapper = new ObjectMapper();
        RestClient restClient = RestClient.builder()
                .baseUrl(baseUrl)
                .requestInterceptor(new TracingInterceptor())
                .requestInterceptor(new AuthenticationInterceptor(
                        ApiKeyCredentialProvider.bearer(API_KEY)))
                .build();

        ErrorMapper errorMapper = new ErrorMapper(objectMapper);
        StructuredOutputBinder binder = new StructuredOutputBinder(objectMapper);

        client = new DefaultEnterpriseAIClient(
                new RuntimeServiceClient(restClient, objectMapper, errorMapper, binder, configuration),
                new StreamingClient(restClient, objectMapper, errorMapper, binder, configuration),
                new RetryPolicy(configuration),
                configuration,
                new AIMetrics(new SimpleMeterRegistry()));
    }

    @Test
    @DisplayName("completes a request over a real connection, carrying credentials and identity")
    void completesOverRealTransport() {
        ChatResponse response = client.chat(ChatRequest.builder()
                .promptId("customer-summary")
                .variable("customerId", "cust-42")
                .tenantId("acme")
                .build());

        assertThat(response.content()).isEqualTo("The account is in good standing.");
        assertThat(response.model()).isEqualTo("claude-opus-5");
        assertThat(response.usage().totalTokens()).isEqualTo(1500);
        assertThat(response.cost().totalCost().doubleValue()).isEqualTo(0.0095d);
    }

    @Test
    @DisplayName("maps a platform policy rejection over the wire to a typed exception")
    void mapsPolicyRejection() {
        assertThatThrownBy(() -> client.chat(ChatRequest.builder()
                .promptId("expensive-report")
                .build()))
                .isInstanceOf(BudgetExceededException.class)
                .satisfies(thrown -> assertThat(((BudgetExceededException) thrown).scope())
                        .isEqualTo("tenant:acme:2026-08"));
    }

    /** Requests carrying the platform credential and a summary prompt succeed. */
    private static void stubSuccess() {
        registerStub("""
                {"request":{"method":"POST","url":"/v1/chat",
                  "headers":{"Authorization":{"equalTo":"Bearer %s"},
                             "X-Enterprise-AI-Application":{"equalTo":"retail-customer-service"}},
                  "bodyPatterns":[{"matchesJsonPath":"$[?(@.promptId == 'customer-summary')]"}]},
                 "response":{"status":200,"headers":{"Content-Type":"application/json"},
                  "jsonBody":{"content":"The account is in good standing.",
                    "provider":"anthropic","model":"claude-opus-5","modelProfile":"enterprise-chat",
                    "promptVersion":"v3.1","finishReason":"STOP","cached":false,
                    "usage":{"inputTokens":1200,"outputTokens":300,"cachedInputTokens":800},
                    "cost":{"inputCost":"0.00200000","outputCost":"0.00750000","currency":"USD"}}}}
                """.formatted(API_KEY));
    }

    /** A prompt the platform refuses to run on budget grounds. */
    private static void stubBudgetRejection() {
        registerStub("""
                {"request":{"method":"POST","url":"/v1/chat",
                  "bodyPatterns":[{"matchesJsonPath":"$[?(@.promptId == 'expensive-report')]"}]},
                 "response":{"status":402,"headers":{"Content-Type":"application/json"},
                  "jsonBody":{"error":{"type":"budget_exceeded","message":"monthly cap reached",
                    "details":{"scope":"tenant:acme:2026-08","spent":"412.50","limit":"400.00"}}}}}
                """);
    }

    private static void registerStub(String mapping) {
        adminClient.post()
                .uri("/__admin/mappings")
                .contentType(MediaType.APPLICATION_JSON)
                .body(mapping)
                .retrieve()
                .toBodilessEntity();
    }
}
