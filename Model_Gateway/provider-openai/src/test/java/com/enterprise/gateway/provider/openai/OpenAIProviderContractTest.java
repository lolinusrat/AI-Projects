package com.enterprise.gateway.provider.openai;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.gateway.auth.CredentialDescriptor;
import com.enterprise.gateway.auth.VendorCredential;
import com.enterprise.gateway.capabilities.Capability;
import com.enterprise.gateway.capabilities.ModelCapabilities;
import com.enterprise.gateway.common.error.AuthenticationException;
import com.enterprise.gateway.common.error.ContextWindowExceededException;
import com.enterprise.gateway.common.error.ProviderErrorException;
import com.enterprise.gateway.common.error.ProviderRateLimitedException;
import com.enterprise.gateway.common.model.ChatResponse;
import com.enterprise.gateway.common.model.FinishReason;
import com.enterprise.gateway.common.model.InferenceRequest;
import com.enterprise.gateway.common.model.Message;
import com.enterprise.gateway.common.model.RequestAttribution;
import com.enterprise.gateway.common.model.StreamChunk;
import com.enterprise.gateway.provider.catalog.ProviderDeployment;
import com.enterprise.gateway.provider.http.ProviderWebClients;
import com.enterprise.gateway.provider.spi.ProviderCall;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.test.StepVerifier;

/**
 * A contract test against a stubbed OpenAI, exercising the real HTTP path.
 *
 * <p>Uses a mock server rather than mocking the adapter's collaborators, because
 * what is worth testing here is the wire format: the JSON actually sent, the
 * JSON actually parsed, and what a real HTTP status turns into. A test that
 * mocked the WebClient would pass while the adapter sent a malformed body.
 */
class OpenAIProviderContractTest {

    private MockWebServer server;
    private OpenAIProvider provider;
    private ProviderDeployment deployment;

    @BeforeEach
    void setUp() throws Exception {
        server = new MockWebServer();
        server.start();

        provider = new OpenAIProvider(
                new ProviderWebClients(WebClient.builder(), null), new ObjectMapper());

        deployment = ProviderDeployment.builder("openai-test", "openai")
                .baseUrl(server.url("/v1").toString())
                .credential(CredentialDescriptor.apiKey("env:TEST", "Authorization"))
                .timeout(Duration.ofSeconds(5))
                .build();
    }

    @AfterEach
    void tearDown() throws Exception {
        server.shutdown();
    }

    private ProviderCall call(InferenceRequest request) {
        return new ProviderCall(request, deployment, "gpt-4.1",
                VendorCredential.HeaderCredential.bearer("test-key", null),
                ModelCapabilities.builder()
                        .supports(Capability.CHAT, Capability.STREAMING, Capability.SYSTEM_PROMPT)
                        .contextWindow(128_000).maxOutputTokens(4_096)
                        .build());
    }

    private InferenceRequest request() {
        return InferenceRequest.builder()
                .modelProfile("enterprise-chat")
                .attribution(RequestAttribution.ofApplication("test-app"))
                .messages(List.of(Message.system("be brief"), Message.user("hello")))
                .build();
    }

    @Test
    @DisplayName("sends the documented request shape and normalises the response")
    void mapsChatRoundTrip() throws Exception {
        server.enqueue(new MockResponse()
                .setHeader("Content-Type", "application/json")
                .setBody("""
                        {
                          "id": "chatcmpl-1",
                          "model": "gpt-4.1-2025-04-14",
                          "choices": [{
                            "index": 0,
                            "message": {"role": "assistant", "content": "hi there"},
                            "finish_reason": "stop"
                          }],
                          "usage": {
                            "prompt_tokens": 20,
                            "completion_tokens": 5,
                            "total_tokens": 25,
                            "prompt_tokens_details": {"cached_tokens": 8}
                          }
                        }
                        """));

        ChatResponse response = provider.chat(call(request())).block();

        assertThat(response).isNotNull();
        assertThat(response.text()).isEqualTo("hi there");
        // The model that actually served it, not the one requested.
        assertThat(response.model()).isEqualTo("gpt-4.1-2025-04-14");
        assertThat(response.finishReason()).isEqualTo(FinishReason.STOP);
        assertThat(response.usage().inputTokens()).isEqualTo(20);
        assertThat(response.usage().cachedInputTokens()).isEqualTo(8);
        assertThat(response.usage().billableInputTokens()).isEqualTo(12);
        assertThat(response.providerRequestId()).isEqualTo("chatcmpl-1");

        RecordedRequest sent = server.takeRequest();
        assertThat(sent.getPath()).isEqualTo("/v1/chat/completions");
        assertThat(sent.getHeader("Authorization")).isEqualTo("Bearer test-key");

        String body = sent.getBody().readUtf8();
        assertThat(body).contains("\"model\":\"gpt-4.1\"");
        assertThat(body).contains("\"role\":\"system\"");
        assertThat(body).contains("\"max_completion_tokens\":4096");
    }

    @Test
    @DisplayName("always asks for usage on a stream, so streamed calls are not invisible to cost")
    void requestsUsageOnStream() throws Exception {
        server.enqueue(new MockResponse()
                .setHeader("Content-Type", "text/event-stream")
                .setBody("""
                        data: {"id":"1","model":"gpt-4.1","choices":[{"index":0,"delta":{"content":"hel"}}]}

                        data: {"id":"1","model":"gpt-4.1","choices":[{"index":0,"delta":{"content":"lo"},"finish_reason":"stop"}]}

                        data: {"id":"1","model":"gpt-4.1","choices":[],"usage":{"prompt_tokens":10,"completion_tokens":2}}

                        data: [DONE]

                        """));

        StepVerifier.create(provider.stream(call(request())))
                .assertNext(chunk -> assertThat(chunk.type()).isEqualTo(StreamChunk.Type.MESSAGE_START))
                .assertNext(chunk -> assertThat(chunk.textDelta()).isEqualTo("hel"))
                .assertNext(chunk -> assertThat(chunk.textDelta()).isEqualTo("lo"))
                .assertNext(chunk -> {
                    assertThat(chunk.type()).isEqualTo(StreamChunk.Type.MESSAGE_COMPLETE);
                    assertThat(chunk.usage().inputTokens()).isEqualTo(10);
                    assertThat(chunk.usage().outputTokens()).isEqualTo(2);
                    assertThat(chunk.finishReason()).isEqualTo(FinishReason.STOP);
                })
                .verifyComplete();

        // Without stream_options.include_usage the vendor reports nothing, and every
        // streamed request costs zero as far as any downstream accounting can tell.
        String body = server.takeRequest().getBody().readUtf8();
        assertThat(body).contains("\"stream\":true");
        assertThat(body).contains("\"include_usage\":true");
    }

    @Test
    @DisplayName("a 429 becomes a retryable rate-limit error carrying the wait hint")
    void translatesRateLimit() {
        server.enqueue(new MockResponse().setResponseCode(429)
                .setHeader("Retry-After", "7")
                .setBody("{\"error\":{\"message\":\"slow down\"}}"));

        StepVerifier.create(provider.chat(call(request())))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(ProviderRateLimitedException.class);
                    ProviderRateLimitedException limited = (ProviderRateLimitedException) error;
                    assertThat(limited.retryable()).isTrue();
                    assertThat(limited.retryAfter()).isEqualTo(Duration.ofSeconds(7));
                })
                .verify();
    }

    @Test
    @DisplayName("a 401 is the gateway's credential failing, and is not retryable")
    void translatesAuthenticationFailure() {
        server.enqueue(new MockResponse().setResponseCode(401)
                .setBody("{\"error\":{\"message\":\"invalid api key\"}}"));

        StepVerifier.create(provider.chat(call(request())))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(AuthenticationException.class);
                    // Failing over would absorb the fact that a key is dead and quietly
                    // double a second provider's bill instead of telling an operator.
                    assertThat(((AuthenticationException) error).retryable()).isFalse();
                })
                .verify();
    }

    @Test
    @DisplayName("a 503 is retryable so the router can fail over")
    void translatesServerErrorAsRetryable() {
        server.enqueue(new MockResponse().setResponseCode(503).setBody("{\"error\":\"overloaded\"}"));

        StepVerifier.create(provider.chat(call(request())))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(ProviderErrorException.class);
                    assertThat(((ProviderErrorException) error).retryable()).isTrue();
                })
                .verify();
    }

    @Test
    @DisplayName("an over-long prompt is recognised rather than passed on as a plain 400")
    void recognisesContextLengthError() {
        server.enqueue(new MockResponse().setResponseCode(400)
                .setBody("{\"error\":{\"code\":\"context_length_exceeded\","
                        + "\"message\":\"maximum context length is 128000 tokens\"}}"));

        StepVerifier.create(provider.chat(call(request())))
                .expectError(ContextWindowExceededException.class)
                .verify();
    }

    @Test
    @DisplayName("declares only what this adapter has implemented")
    void declaresImplementedCapabilities() {
        assertThat(provider.capabilities().supports(Capability.JSON_SCHEMA)).isTrue();
        assertThat(provider.capabilities().supports(Capability.VISION)).isTrue();
        // The vendor offers audio models; this chat-completions mapping does not
        // carry audio, and an honest declaration produces a clean rejection.
        assertThat(provider.capabilities().supports(Capability.AUDIO_INPUT)).isFalse();
        assertThat(provider.providerId()).isEqualTo("openai");
    }
}
