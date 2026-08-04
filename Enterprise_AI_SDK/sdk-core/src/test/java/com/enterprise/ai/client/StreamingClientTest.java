package com.enterprise.ai.client;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.api.ChatRequest;
import com.enterprise.ai.api.StreamChunk;
import com.enterprise.ai.api.exception.GuardrailViolationException;
import com.enterprise.ai.config.SDKConfiguration;
import com.enterprise.ai.context.RequestContext;
import com.enterprise.ai.error.ErrorMapper;
import com.enterprise.ai.structured.StructuredOutputBinder;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;
import reactor.test.StepVerifier;

class StreamingClientTest {

    private MockWebServer runtimeService;
    private StreamingClient client;

    @BeforeEach
    void startRuntimeService() throws IOException {
        runtimeService = new MockWebServer();
        runtimeService.start();

        ObjectMapper objectMapper = new ObjectMapper();
        SDKConfiguration configuration = SDKConfiguration.builder()
                .runtimeServiceUrl(runtimeService.url("/").toString())
                .applicationId("test-app")
                .build();

        client = new StreamingClient(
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
    @DisplayName("emits deltas then a terminal chunk carrying usage and cost")
    void streamsDeltasAndTerminalAccounting() {
        runtimeService.enqueue(sseResponse("""
                data: {"type":"delta","text":"Your "}

                data: {"type":"delta","text":"account "}

                data: {"type":"delta","text":"is healthy."}

                data: {"type":"final","finishReason":"STOP",\
                "usage":{"inputTokens":900,"outputTokens":120,"cachedInputTokens":0},\
                "cost":{"inputCost":"0.00150000","outputCost":"0.00300000","currency":"USD"}}

                data: [DONE]

                """));

        List<StreamChunk> chunks = new ArrayList<>();
        client.stream(ChatRequest.of("How is my account?"), context(), chunk -> { })
                .doOnNext(chunks::add)
                .blockLast();

        assertThat(chunks).hasSize(4);
        assertThat(chunks.subList(0, 3)).allSatisfy(chunk -> assertThat(chunk.last()).isFalse());
        assertThat(chunks.stream().map(StreamChunk::text).reduce("", String::concat))
                .isEqualTo("Your account is healthy.");

        // The whole point: a streamed answer is accounted for exactly like a blocking one.
        StreamChunk terminal = chunks.get(3);
        assertThat(terminal.last()).isTrue();
        assertThat(terminal.usage().totalTokens()).isEqualTo(1020);
        assertThat(terminal.cost().totalCost()).isEqualByComparingTo(new BigDecimal("0.00450000"));
    }

    @Test
    @DisplayName("hands the terminal chunk to the completion callback for metering")
    void notifiesCompletionCallback() {
        runtimeService.enqueue(sseResponse("""
                data: {"type":"delta","text":"hi"}

                data: {"type":"final","finishReason":"STOP",\
                "usage":{"inputTokens":10,"outputTokens":2,"cachedInputTokens":0},\
                "cost":{"inputCost":"0.00001000","outputCost":"0.00002000","currency":"USD"}}

                """));

        AtomicReference<StreamChunk> observed = new AtomicReference<>();
        client.stream(ChatRequest.of("hi"), context(), observed::set).blockLast();

        assertThat(observed.get()).isNotNull();
        assertThat(observed.get().usage().totalTokens()).isEqualTo(12);
    }

    @Test
    @DisplayName("a mid-stream platform error surfaces as the same typed exception")
    void mapsMidStreamErrors() {
        // A failure that arrives after streaming has begun must not degrade into a
        // generic IO error — callers catch the same exception either way.
        runtimeService.enqueue(sseResponse("""
                data: {"type":"delta","text":"partial"}

                data: {"type":"error","error":{"type":"guardrail_violation","message":"blocked",\
                "details":{"guardrail":"pii-egress","reasons":["tax id detected"]}}}

                """));

        StepVerifier.create(client.stream(ChatRequest.of("leak something"), context(), chunk -> { }))
                .expectNextMatches(chunk -> chunk.text().equals("partial"))
                .expectError(GuardrailViolationException.class)
                .verify();
    }

    @Test
    @DisplayName("an error before the stream starts maps from the HTTP status")
    void mapsPreStreamErrors() {
        runtimeService.enqueue(new MockResponse()
                .setResponseCode(402)
                .setHeader("Content-Type", "application/json")
                .setBody("""
                        {"error":{"type":"budget_exceeded","message":"cap reached",
                         "details":{"scope":"tenant:acme","spent":"5","limit":"4"}}}"""));

        StepVerifier.create(client.stream(ChatRequest.of("anything"), context(), chunk -> { }))
                .expectError(com.enterprise.ai.api.exception.BudgetExceededException.class)
                .verify();
    }

    @Test
    @DisplayName("a stream that ends without a final event still terminates cleanly")
    void synthesisesMissingTerminalChunk() {
        runtimeService.enqueue(sseResponse("""
                data: {"type":"delta","text":"truncated"}

                """));

        List<StreamChunk> chunks = new ArrayList<>();
        client.stream(ChatRequest.of("hi"), context(), chunk -> { })
                .doOnNext(chunks::add)
                .blockLast();

        assertThat(chunks).hasSize(2);
        assertThat(chunks.get(1).last()).isTrue();
    }

    private MockResponse sseResponse(String body) {
        return new MockResponse()
                .setResponseCode(200)
                .setHeader("Content-Type", "text/event-stream")
                .setBody(body);
    }

    private RequestContext context() {
        return RequestContext.builder()
                .applicationId("test-app")
                .useCase("unit-test")
                .environment("test")
                .region("local")
                .build();
    }
}
