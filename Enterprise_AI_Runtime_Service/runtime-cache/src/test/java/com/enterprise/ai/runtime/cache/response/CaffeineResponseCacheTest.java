package com.enterprise.ai.runtime.cache.response;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.cache.NoOpResponseCache;
import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.model.ChatInvocation;
import com.enterprise.ai.runtime.common.model.ChatOutcome;
import com.enterprise.ai.runtime.common.model.Cost;
import com.enterprise.ai.runtime.common.model.FinishReason;
import com.enterprise.ai.runtime.common.model.TokenUsage;
import com.enterprise.ai.runtime.common.testing.RuntimeFixtures;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

class CaffeineResponseCacheTest {

    private static ChatOutcome outcome() {
        return new ChatOutcome("cached answer", null, "anthropic", "claude-opus-5",
                "enterprise-chat", "v3.1", new TokenUsage(100, 20, 0),
                new Cost(new BigDecimal("0.01"), new BigDecimal("0.02"), "USD"),
                FinishReason.STOP, false, null, Map.of());
    }

    private static CaffeineResponseCache cache() {
        return new CaffeineResponseCache(100, Duration.ofHours(1), new ResponseCacheKeyFactory());
    }

    @Test
    void storesAndServes() {
        CaffeineResponseCache cache = cache();
        ExecutionContext context = RuntimeFixtures.preparedContext(RuntimeFixtures.invocation(),
                RuntimeFixtures.policiesWithCache(Duration.ofMinutes(5)), false);

        StepVerifier.create(cache.lookup(context)).verifyComplete();
        StepVerifier.create(cache.store(context, outcome())).verifyComplete();

        StepVerifier.create(cache.lookup(context))
                .assertNext(hit -> assertThat(hit.content()).isEqualTo("cached answer"))
                .verifyComplete();
    }

    @Test
    @DisplayName("a disabled cache policy means nothing is stored or served")
    void respectsDisabledPolicy() {
        CaffeineResponseCache cache = cache();
        ExecutionContext context = RuntimeFixtures.preparedContext();

        StepVerifier.create(cache.store(context, outcome())).verifyComplete();
        StepVerifier.create(cache.lookup(context)).verifyComplete();
        assertThat(cache.size()).isZero();
    }

    @Test
    @DisplayName("a caller can opt out of the cache, and policy is still what enables it")
    void respectsCallerOptOut() {
        CaffeineResponseCache cache = cache();
        ChatInvocation optedOut = ChatInvocation.builder()
                .promptId("customer-summary")
                .variables(Map.of("customerId", "cust-42"))
                .cacheable(false)
                .build();

        ExecutionContext context = RuntimeFixtures.preparedContext(optedOut,
                RuntimeFixtures.policiesWithCache(Duration.ofMinutes(5)), false);

        StepVerifier.create(cache.store(context, outcome())).verifyComplete();
        StepVerifier.create(cache.lookup(context)).verifyComplete();
    }

    @Test
    @DisplayName("a streamed response is not cached unless policy says so")
    void doesNotCacheStreamsByDefault() {
        // A cancelled stream has incomplete text; storing it would serve a
        // truncated answer to everyone who asks the same question next.
        CaffeineResponseCache cache = cache();
        ExecutionContext streaming = RuntimeFixtures.preparedContext(RuntimeFixtures.invocation(),
                RuntimeFixtures.policiesWithCache(Duration.ofMinutes(5)), true);

        StepVerifier.create(cache.store(streaming, outcome())).verifyComplete();
        assertThat(cache.size()).isZero();
    }

    @Test
    @DisplayName("an entry past its ttl is a miss and is evicted")
    void expiresEntries() {
        CaffeineResponseCache cache = cache();
        ExecutionContext context = RuntimeFixtures.preparedContext(RuntimeFixtures.invocation(),
                RuntimeFixtures.policiesWithCache(Duration.ofMillis(1)), false);

        cache.store(context, outcome()).block();

        // Per-entry expiry is checked on read, so no sleep is needed beyond the ttl.
        StepVerifier.create(reactor.core.publisher.Mono.delay(Duration.ofMillis(30))
                        .then(cache.lookup(context)))
                .verifyComplete();
    }

    @Test
    @DisplayName("a cache hit is never re-stored")
    void doesNotRestoreCacheHits() {
        CaffeineResponseCache cache = cache();
        ExecutionContext context = RuntimeFixtures.preparedContext(RuntimeFixtures.invocation(),
                RuntimeFixtures.policiesWithCache(Duration.ofMinutes(5)), false);

        StepVerifier.create(cache.store(context, outcome().asCacheHit())).verifyComplete();
        assertThat(cache.size()).isZero();
    }

    @Test
    @DisplayName("the no-op cache is a null object, so no call site needs a null check")
    void noOpCacheNeverHits() {
        NoOpResponseCache cache = new NoOpResponseCache();
        ExecutionContext context = RuntimeFixtures.preparedContext();

        StepVerifier.create(cache.lookup(context)).verifyComplete();
        StepVerifier.create(cache.store(context, outcome())).verifyComplete();
        assertThat(cache.key(context)).isEqualTo("disabled");
    }

    @Test
    @DisplayName("a cache hit zeroes cost so the saving is not billed back to the tenant")
    void cacheHitZeroesCost() {
        ChatOutcome hit = outcome().asCacheHit();

        assertThat(hit.cached()).isTrue();
        assertThat(hit.finishReason()).isEqualTo(FinishReason.CACHED);
        assertThat(hit.cost().totalCost()).isEqualByComparingTo("0");
        // Usage is kept, so the saving stays measurable.
        assertThat(hit.usage().totalTokens()).isEqualTo(120);
    }
}
