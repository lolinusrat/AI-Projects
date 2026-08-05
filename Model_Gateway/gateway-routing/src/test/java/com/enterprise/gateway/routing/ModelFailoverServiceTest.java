package com.enterprise.gateway.routing;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.gateway.common.error.ContextWindowExceededException;
import com.enterprise.gateway.common.error.ProviderErrorException;
import com.enterprise.gateway.common.error.ProviderUnavailableException;
import com.enterprise.gateway.common.model.RoutingAttempt;
import com.enterprise.gateway.common.model.StreamChunk;
import com.enterprise.gateway.health.ProviderHealthMonitor;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class ModelFailoverServiceTest {

    private ModelFailoverService failover;
    private List<ResolvedTarget> candidates;

    @BeforeEach
    void setUp() {
        failover = new ModelFailoverService(new ProviderHealthMonitor());
        candidates = List.of(
                RoutingTestFixtures.target("anthropic", "anthropic-prod", "claude-sonnet-5", 10),
                RoutingTestFixtures.target("openai", "openai-prod", "gpt-4.1", 20),
                RoutingTestFixtures.target("gemini", "gemini-prod", "gemini-2.5-pro", 30));
    }

    @Test
    @DisplayName("uses the first candidate when it succeeds, and tries no others")
    void stopsAtFirstSuccess() {
        AtomicInteger calls = new AtomicInteger();

        ModelFailoverService.Outcome<String> outcome = failover.execute(candidates, RoutingPolicy.DEFAULT,
                target -> {
                    calls.incrementAndGet();
                    return Mono.just("answered by " + target.providerId());
                }).block();

        assertThat(calls.get()).isEqualTo(1);
        assertThat(outcome).isNotNull();
        assertThat(outcome.result()).isEqualTo("answered by anthropic");
        assertThat(outcome.attempts()).isEqualTo(1);
    }

    @Test
    @DisplayName("moves to the next deployment on a retryable failure")
    void failsOverOnRetryableError() {
        ModelFailoverService.Outcome<String> outcome = failover.execute(candidates, RoutingPolicy.DEFAULT,
                target -> target.providerId().equals("anthropic")
                        ? Mono.error(new ProviderErrorException("anthropic", 503, "unavailable", true))
                        : Mono.just("answered by " + target.providerId())).block();

        assertThat(outcome).isNotNull();
        assertThat(outcome.result()).isEqualTo("answered by openai");
        assertThat(outcome.attempts()).isEqualTo(2);
        assertThat(outcome.trail()).hasSize(2);
        assertThat(outcome.trail().get(0).outcome()).isEqualTo(RoutingAttempt.Outcome.FAILED);
        assertThat(outcome.trail().get(1).outcome()).isEqualTo(RoutingAttempt.Outcome.SUCCESS);
    }

    @Test
    @DisplayName("a non-retryable failure stops immediately instead of wasting attempts")
    void doesNotFailOverOnNonRetryable() {
        AtomicInteger calls = new AtomicInteger();

        StepVerifier.create(failover.execute(candidates, RoutingPolicy.DEFAULT, target -> {
                    calls.incrementAndGet();
                    return Mono.error(new ContextWindowExceededException("claude-sonnet-5", 300_000, 200_000));
                }))
                .expectError(ContextWindowExceededException.class)
                .verify();

        // A prompt too long for one model is not made shorter by a second provider.
        // Trying anyway turns one clear error into three slow ones.
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("the policy's attempt ceiling is honoured")
    void honoursMaxAttempts() {
        AtomicInteger calls = new AtomicInteger();
        RoutingPolicy twoAttempts = new RoutingPolicy(RoutingPolicy.Strategy.PRIORITY, true, 2, false);

        StepVerifier.create(failover.execute(candidates, twoAttempts, target -> {
                    calls.incrementAndGet();
                    return Mono.error(new ProviderErrorException(target.providerId(), 503, "down", true));
                }))
                .expectError(ProviderUnavailableException.class)
                .verify();

        assertThat(calls.get()).isEqualTo(2);
    }

    @Test
    @DisplayName("failover disabled means exactly one attempt")
    void respectsFailoverDisabled() {
        AtomicInteger calls = new AtomicInteger();

        StepVerifier.create(failover.execute(candidates, RoutingPolicy.NO_FAILOVER, target -> {
                    calls.incrementAndGet();
                    return Mono.error(new ProviderErrorException(target.providerId(), 503, "down", true));
                }))
                .expectError()
                .verify();

        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    @DisplayName("exhausting every candidate reports what was tried")
    void reportsEverythingTriedWhenExhausted() {
        StepVerifier.create(failover.execute(candidates, RoutingPolicy.DEFAULT,
                        target -> Mono.error(new ProviderErrorException(target.providerId(), 503, "down", true))))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(ProviderUnavailableException.class);
                    ProviderUnavailableException unavailable = (ProviderUnavailableException) error;
                    // "Anthropic unavailable" and "all three down" are different
                    // incidents, and only the second tells an operator where to look.
                    assertThat(unavailable.attempted()).hasSize(3);
                    assertThat(unavailable.getMessage()).contains("anthropic", "openai", "gemini");
                })
                .verify();
    }

    @Test
    @DisplayName("a stream that fails before its first chunk fails over transparently")
    void streamFailsOverBeforeFirstChunk() {
        List<RoutingAttempt> trail = new ArrayList<>();

        Flux<StreamChunk> stream = failover.executeStream(candidates, RoutingPolicy.DEFAULT,
                target -> target.providerId().equals("anthropic")
                        ? Flux.error(new ProviderErrorException("anthropic", 503, "down", true))
                        : Flux.just(StreamChunk.text("hello"), StreamChunk.text(" world")),
                trail);

        StepVerifier.create(stream)
                .assertNext(chunk -> assertThat(chunk.textDelta()).isEqualTo("hello"))
                .assertNext(chunk -> assertThat(chunk.textDelta()).isEqualTo(" world"))
                .verifyComplete();
    }

    @Test
    @DisplayName("a stream that fails mid-flight reports in band rather than restarting")
    void streamDoesNotFailOverAfterDelivery() {
        List<RoutingAttempt> trail = new ArrayList<>();
        AtomicInteger calls = new AtomicInteger();

        Flux<StreamChunk> stream = failover.executeStream(candidates, RoutingPolicy.DEFAULT,
                target -> {
                    calls.incrementAndGet();
                    return Flux.concat(
                            Flux.just(StreamChunk.text("partial")),
                            Flux.error(new ProviderErrorException(target.providerId(), 503, "died", true)));
                }, trail);

        StepVerifier.create(stream)
                .assertNext(chunk -> assertThat(chunk.textDelta()).isEqualTo("partial"))
                // Restarting on another provider would duplicate the prefix and splice
                // two different generations together. An in-band error is the only
                // honest option once text has reached the caller.
                .assertNext(chunk -> {
                    assertThat(chunk.type()).isEqualTo(StreamChunk.Type.ERROR);
                    assertThat(chunk.errorCode()).isEqualTo("provider_error");
                })
                .verifyComplete();

        assertThat(calls.get()).isEqualTo(1);
    }
}
