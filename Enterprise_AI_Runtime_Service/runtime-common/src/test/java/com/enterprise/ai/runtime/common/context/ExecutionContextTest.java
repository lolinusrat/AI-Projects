package com.enterprise.ai.runtime.common.context;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprise.ai.runtime.common.model.CallerIdentity;
import com.enterprise.ai.runtime.common.model.ChatInvocation;
import com.enterprise.ai.runtime.common.model.Cost;
import com.enterprise.ai.runtime.common.model.TokenUsage;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class ExecutionContextTest {

    private static ExecutionContext context() {
        CallerIdentity caller = new CallerIdentity("trace-1", "req-1", "retail-dashboard",
                "customer-summary", "production", "australia", "u-1", "acme", "s-1", Map.of());
        return new ExecutionContext(caller, ChatInvocation.builder().promptId("p").build(), false);
    }

    @Test
    @DisplayName("naming the stage that should have run beats a NullPointerException three stages later")
    void requireNamesTheProducingStage() {
        assertThatThrownBy(() -> context().requirePrompt())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PromptResolutionStage");

        assertThatThrownBy(() -> context().requirePolicies())
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("PolicyResolutionStage");
    }

    @Test
    @DisplayName("token usage accumulates without loss under concurrent writers")
    void accumulatesUsageConcurrently() throws Exception {
        // Not a theoretical concern: a reactive pipeline hops schedulers at every
        // I/O boundary, so nothing guarantees two stages write from one thread.
        ExecutionContext context = context();
        int writers = 16;
        int perWriter = 200;

        ExecutorService pool = Executors.newFixedThreadPool(writers);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(writers);

        for (int i = 0; i < writers; i++) {
            pool.submit(() -> {
                try {
                    start.await();
                    for (int n = 0; n < perWriter; n++) {
                        context.addTokenUsage(new TokenUsage(1, 2, 0));
                        context.addCost(new Cost(new BigDecimal("0.01"), new BigDecimal("0.02"), "USD"));
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } finally {
                    done.countDown();
                }
            });
        }

        start.countDown();
        assertThat(done.await(20, TimeUnit.SECONDS)).isTrue();
        pool.shutdownNow();

        long expected = (long) writers * perWriter;
        assertThat(context.tokenUsage().inputTokens()).isEqualTo(expected);
        assertThat(context.tokenUsage().outputTokens()).isEqualTo(expected * 2);
        assertThat(context.cost().totalCost())
                .isEqualByComparingTo(new BigDecimal("0.03").multiply(BigDecimal.valueOf(expected)));
    }

    @Test
    @DisplayName("metadata and timings survive concurrent writes from many stages")
    void collectsTimingsConcurrently() throws Exception {
        ExecutionContext context = context();
        List<String> stages = List.of("a", "b", "c", "d", "e", "f", "g", "h");

        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch done = new CountDownLatch(stages.size());
        stages.forEach(stage -> pool.submit(() -> {
            context.recordTiming(stage, Duration.ofMillis(5));
            context.putMetadata(stage, "done");
            done.countDown();
        }));

        assertThat(done.await(10, TimeUnit.SECONDS)).isTrue();
        pool.shutdownNow();

        assertThat(context.timings()).containsOnlyKeys(stages.toArray(String[]::new));
        assertThat(context.metadata()).hasSize(stages.size());
    }

    @Test
    @DisplayName("a short circuit is visible to every later stage")
    void recordsShortCircuit() {
        ExecutionContext context = context();
        assertThat(context.isShortCircuited()).isFalse();

        context.shortCircuit(new com.enterprise.ai.runtime.common.model.ChatOutcome(
                "cached answer", null, "anthropic", "claude-opus-5", "enterprise-chat", "v3.1",
                TokenUsage.ZERO, Cost.ZERO_USD, null, true, null, Map.of()));

        assertThat(context.isShortCircuited()).isTrue();
        assertThat(context.shortCircuitOutcome()).hasValueSatisfying(
                outcome -> assertThat(outcome.content()).isEqualTo("cached answer"));
    }

    @Test
    @DisplayName("tenant falls back to a stable key so budget counters are never addressed by null")
    void defaultsTenant() {
        CallerIdentity anonymous = new CallerIdentity("t", "r", "app", "uc", "prod", "au",
                null, null, null, Map.of());
        ExecutionContext context =
                new ExecutionContext(anonymous, ChatInvocation.builder().promptId("p").build(), false);

        assertThat(context.tenant()).isEqualTo(CallerIdentity.DEFAULT_TENANT);
    }
}
