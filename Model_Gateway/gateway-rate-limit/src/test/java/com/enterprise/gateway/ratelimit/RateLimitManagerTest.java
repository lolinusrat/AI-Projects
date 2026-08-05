package com.enterprise.gateway.ratelimit;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.gateway.common.error.ProviderRateLimitedException;
import com.enterprise.gateway.common.error.QuotaExceededException;
import java.time.Duration;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

class RateLimitManagerTest {

    private InMemoryTokenBucketLimiter limiter;
    private ConcurrencyLimiter concurrency;
    private RateLimitManager manager;

    @BeforeEach
    void setUp() {
        limiter = new InMemoryTokenBucketLimiter();
        concurrency = new ConcurrencyLimiter();
        manager = new RateLimitManager(limiter, concurrency);
    }

    @Test
    @DisplayName("admits a request that is within every ceiling")
    void admitsWithinLimits() {
        LimitSpec deployment = new LimitSpec("openai/prod", 100, 100_000, 10);

        StepVerifier.create(manager.acquire(deployment, LimitSpec.unlimited("app"), 500))
                .assertNext(lease -> assertThat(lease.reservedTokens()).isEqualTo(500))
                .verifyComplete();
    }

    @Test
    @DisplayName("refuses once the request budget is spent, and says how long to wait")
    void refusesOverRequestLimit() {
        LimitSpec deployment = new LimitSpec("openai/rpm", 2, 0, 0);
        LimitSpec noQuota = LimitSpec.unlimited("app");

        manager.acquire(deployment, noQuota, 0).block();
        manager.acquire(deployment, noQuota, 0).block();

        StepVerifier.create(manager.acquire(deployment, noQuota, 0))
                .expectErrorSatisfies(error -> {
                    assertThat(error).isInstanceOf(ProviderRateLimitedException.class);
                    ProviderRateLimitedException rateLimited = (ProviderRateLimitedException) error;
                    assertThat(rateLimited.scope()).isEqualTo(RateLimitDecision.SCOPE_RPM);
                    assertThat(rateLimited.retryAfter()).isNotNull();
                    assertThat(rateLimited.retryable()).isTrue();
                })
                .verify();
    }

    @Test
    @DisplayName("an exhausted application quota is a different failure from a full provider")
    void distinguishesQuotaFromProviderLimit() {
        LimitSpec unlimited = LimitSpec.unlimited("openai/prod");
        LimitSpec quota = new LimitSpec("tenant-a:reports", 1, 0, 0);

        manager.acquire(unlimited, quota, 0).block();

        // The distinction matters to the router: a full provider is worth failing
        // over from, an exhausted application quota is not — no other provider
        // will help, and trying spends a second vendor's capacity for nothing.
        StepVerifier.create(manager.acquire(unlimited, quota, 0))
                .expectError(QuotaExceededException.class)
                .verify();
    }

    @Test
    @DisplayName("a refusal at the token stage gives back the request token it already took")
    void unwindsEarlierAcquisitionsOnRefusal() {
        LimitSpec deployment = new LimitSpec("openai/both", 10, 100, 0);
        LimitSpec noQuota = LimitSpec.unlimited("app");

        // Asks for more tokens than the bucket holds, so RPM succeeds and TPM refuses.
        StepVerifier.create(manager.acquire(deployment, noQuota, 100_000))
                .expectError(ProviderRateLimitedException.class)
                .verify();

        // Without unwinding, the RPM token spent on that doomed attempt would be
        // lost, and a deployment sitting at its token ceiling would slowly appear
        // to be at its request ceiling too.
        StepVerifier.create(limiter.tryAcquire("rpm:openai/both", 10, 10,
                        Duration.ofMinutes(1), "test"))
                .assertNext(decision -> assertThat(decision.allowed()).isTrue())
                .verifyComplete();
    }

    @Test
    @DisplayName("concurrency slots are returned when the lease is released")
    void releasesConcurrencySlot() {
        LimitSpec deployment = new LimitSpec("openai/conc", 0, 0, 1);
        LimitSpec noQuota = LimitSpec.unlimited("app");

        RateLimitLease first = manager.acquire(deployment, noQuota, 0).block();
        assertThat(first).isNotNull();

        StepVerifier.create(manager.acquire(deployment, noQuota, 0))
                .expectError(ProviderRateLimitedException.class)
                .verify();

        first.release();

        StepVerifier.create(manager.acquire(deployment, noQuota, 0))
                .expectNextCount(1)
                .verifyComplete();
    }

    @Test
    @DisplayName("releasing a lease twice does not inflate the concurrency ceiling")
    void doubleReleaseIsIdempotent() {
        LimitSpec deployment = new LimitSpec("openai/idem", 0, 0, 1);
        LimitSpec noQuota = LimitSpec.unlimited("app");

        RateLimitLease lease = manager.acquire(deployment, noQuota, 0).block();
        assertThat(lease).isNotNull();
        lease.release();
        lease.release();

        // One slot back, not two. A double release on a semaphore silently raises
        // its ceiling, which would make the limiter worse than having none.
        manager.acquire(deployment, noQuota, 0).block();
        StepVerifier.create(manager.acquire(deployment, noQuota, 0))
                .expectError(ProviderRateLimitedException.class)
                .verify();
    }

    @Test
    @DisplayName("settling an over-estimate returns the unused token budget")
    void settleRefundsOverEstimate() {
        LimitSpec deployment = new LimitSpec("openai/tpm", 0, 1000, 0);
        LimitSpec noQuota = LimitSpec.unlimited("app");

        RateLimitLease lease = manager.acquire(deployment, noQuota, 900).block();
        assertThat(lease).isNotNull();

        // Only 100 were really used, so 800 go back. Without the refund a
        // consistently conservative estimate would throttle an account well below
        // its actual budget.
        lease.settle(100).block();

        StepVerifier.create(limiter.tryAcquire("tpm:openai/tpm", 800, 1000,
                        Duration.ofMinutes(1), "test"))
                .assertNext(decision -> assertThat(decision.allowed()).isTrue())
                .verifyComplete();
    }

    @Test
    @DisplayName("a zero limit means unlimited, not blocked")
    void zeroMeansUnlimited() {
        LimitSpec none = LimitSpec.unlimited("selfhosted/vllm");

        for (int i = 0; i < 50; i++) {
            assertThat(manager.acquire(none, LimitSpec.unlimited("app"), 10_000).block()).isNotNull();
        }
    }
}
