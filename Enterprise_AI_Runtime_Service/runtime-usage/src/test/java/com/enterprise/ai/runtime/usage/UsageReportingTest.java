package com.enterprise.ai.runtime.usage;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.BudgetExceededException;
import com.enterprise.ai.runtime.common.model.ChatOutcome;
import com.enterprise.ai.runtime.common.model.Cost;
import com.enterprise.ai.runtime.common.model.FinishReason;
import com.enterprise.ai.runtime.common.model.TokenUsage;
import com.enterprise.ai.runtime.common.spi.RuntimeEventPublisher;
import com.enterprise.ai.runtime.common.testing.RuntimeFixtures;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class UsageReportingTest {

    private final List<RuntimeEventPublisher.RuntimeEvent> published = new ArrayList<>();

    private final RuntimeEventPublisher events = event -> {
        published.add(event);
        return Mono.empty();
    };

    private static ChatOutcome outcome() {
        return new ChatOutcome("answer", null, "anthropic", "claude-opus-5", "enterprise-chat",
                "v3.1", new TokenUsage(100, 20, 10),
                new Cost(new BigDecimal("0.01"), new BigDecimal("0.02"), "USD"),
                FinishReason.STOP, false, 0.93d, Map.of());
    }

    @Test
    @DisplayName("a completed request writes one ledger row with everything chargeback needs")
    void recordsSuccess() {
        InMemoryUsageLedgerStore store = new InMemoryUsageLedgerStore(100);
        DefaultUsageReporter reporter = new DefaultUsageReporter(store, events);

        ExecutionContext context = RuntimeFixtures.preparedContext();
        context.addTokenUsage(new TokenUsage(100, 20, 10));
        context.addCost(new Cost(new BigDecimal("0.01"), new BigDecimal("0.02"), "USD"));
        context.putMetadata("provider", "anthropic");
        context.putMetadata("model", "claude-opus-5");

        StepVerifier.create(reporter.record(context, outcome())).verifyComplete();

        StepVerifier.create(store.recent("acme", 10))
                .assertNext(row -> {
                    assertThat(row.application()).isEqualTo("retail-dashboard");
                    assertThat(row.useCase()).isEqualTo("customer-summary");
                    assertThat(row.tenant()).isEqualTo("acme");
                    // The field that answers "why did this answer look like that"
                    // six months and two prompt revisions later.
                    assertThat(row.promptVersion()).isEqualTo("v3.1");
                    assertThat(row.provider()).isEqualTo("anthropic");
                    assertThat(row.cost()).isEqualByComparingTo("0.03");
                    assertThat(row.outcome()).isEqualTo(UsageRecord.OUTCOME_SUCCESS);
                    assertThat(row.isFailure()).isFalse();
                })
                .verifyComplete();

        assertThat(published).singleElement().satisfies(event ->
                assertThat(event.type())
                        .isEqualTo(RuntimeEventPublisher.RuntimeEvent.REQUEST_COMPLETED));
    }

    @Test
    @DisplayName("a failure is recorded too: nobody investigates why the successes succeeded")
    void recordsFailure() {
        InMemoryUsageLedgerStore store = new InMemoryUsageLedgerStore(100);
        DefaultUsageReporter reporter = new DefaultUsageReporter(store, events);

        ExecutionContext context = RuntimeFixtures.preparedContext();
        StepVerifier.create(reporter.recordFailure(context, "budget_exceeded",
                        new BudgetExceededException("tenant:acme:2026-08",
                                new BigDecimal("412.50"), new BigDecimal("400.00"), "cost")))
                .verifyComplete();

        StepVerifier.create(store.recent("acme", 10))
                .assertNext(row -> {
                    assertThat(row.outcome()).isEqualTo("budget_exceeded");
                    assertThat(row.isFailure()).isTrue();
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("a failure before a provider is chosen does not blow up while being recorded")
    void recordsFailureWithNoProviderYet() {
        // Regression: RuntimeEvent copies its attributes with Map.copyOf, which
        // rejects nulls. Provider, model and promptVersion are exactly the fields
        // that are absent on an early failure, so inserting them turned every
        // guardrail block into a NullPointerException raised while recording it.
        InMemoryUsageLedgerStore store = new InMemoryUsageLedgerStore(100);
        DefaultUsageReporter reporter = new DefaultUsageReporter(store, events);

        ExecutionContext bare = RuntimeFixtures.freshContext();

        StepVerifier.create(reporter.recordFailure(bare, "invalid_request",
                        new IllegalArgumentException("bad request"))).verifyComplete();

        assertThat(published).singleElement().satisfies(event -> {
            assertThat(event.type()).isEqualTo(RuntimeEventPublisher.RuntimeEvent.REQUEST_FAILED);
            assertThat(event.attributes()).doesNotContainKey("provider");
            assertThat(event.attributes()).containsEntry("outcome", "invalid_request");
        });
    }

    @Test
    @DisplayName("a ledger failure never fails a request that already has its answer")
    void swallowsStoreFailures() {
        UsageLedgerStore broken = new UsageLedgerStore() {
            @Override
            public Mono<Void> append(UsageRecord record) {
                return Mono.error(new IllegalStateException("database unavailable"));
            }

            @Override
            public reactor.core.publisher.Flux<UsageRecord> recent(String tenant, int limit) {
                return reactor.core.publisher.Flux.empty();
            }
        };

        StepVerifier.create(new DefaultUsageReporter(broken, events)
                        .record(RuntimeFixtures.preparedContext(), outcome()))
                .verifyComplete();
    }

    @Test
    @DisplayName("cost travels as a string, because JSON numbers are doubles")
    void publishesCostAsString() {
        DefaultUsageReporter reporter =
                new DefaultUsageReporter(new InMemoryUsageLedgerStore(10), events);

        ExecutionContext context = RuntimeFixtures.preparedContext();
        context.addCost(new Cost(new BigDecimal("0.00000017"), new BigDecimal("0.00000045"), "USD"));

        reporter.record(context, outcome()).block();

        assertThat(published).singleElement().satisfies(event ->
                assertThat(event.attributes().get("cost")).isEqualTo("0.00000062"));
    }

    @Test
    @DisplayName("the in-memory store is bounded, so a missing durable store is obvious not fatal")
    void boundsTheInMemoryStore() {
        InMemoryUsageLedgerStore store = new InMemoryUsageLedgerStore(3);
        DefaultUsageReporter reporter = new DefaultUsageReporter(store, events);

        for (int i = 0; i < 10; i++) {
            reporter.record(RuntimeFixtures.preparedContext(), outcome()).block();
        }

        assertThat(store.size()).isEqualTo(3);
    }

    @Test
    @DisplayName("recent rows are returned newest first, which is what an incident needs")
    void returnsNewestFirst() {
        InMemoryUsageLedgerStore store = new InMemoryUsageLedgerStore(10);

        for (int i = 0; i < 3; i++) {
            store.append(new UsageRecord("req-" + i, "trace", java.time.Instant.now(),
                    "app", "uc", "test", "au", "acme", null, "p", "v1", "profile",
                    "anthropic", "model", 1, 1, 0, BigDecimal.ONE, "USD",
                    java.time.Duration.ofMillis(10), false, false, null,
                    UsageRecord.OUTCOME_SUCCESS)).block();
        }

        StepVerifier.create(store.recent("acme", 10).map(UsageRecord::requestId))
                .expectNext("req-2", "req-1", "req-0")
                .verifyComplete();
    }

    @Test
    void filtersByTenant() {
        InMemoryUsageLedgerStore store = new InMemoryUsageLedgerStore(10);
        store.append(new UsageRecord("r1", "t", java.time.Instant.now(), "app", "uc", "test", "au",
                "acme", null, "p", "v", "profile", "prov", "m", 1, 1, 0, BigDecimal.ONE, "USD",
                java.time.Duration.ZERO, false, false, null, "success")).block();
        store.append(new UsageRecord("r2", "t", java.time.Instant.now(), "app", "uc", "test", "au",
                "globex", null, "p", "v", "profile", "prov", "m", 1, 1, 0, BigDecimal.ONE, "USD",
                java.time.Duration.ZERO, false, false, null, "success")).block();

        StepVerifier.create(store.recent("globex", 10).map(UsageRecord::requestId))
                .expectNext("r2")
                .verifyComplete();
    }
}
