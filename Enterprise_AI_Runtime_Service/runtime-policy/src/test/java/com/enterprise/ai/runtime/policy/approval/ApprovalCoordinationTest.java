package com.enterprise.ai.runtime.policy.approval;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.policy.ApprovalPolicy;
import com.enterprise.ai.runtime.common.spi.ApprovalCoordinator;
import com.enterprise.ai.runtime.common.testing.RuntimeFixtures;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

class ApprovalCoordinationTest {

    private InMemoryApprovalGateway gateway;
    private DefaultApprovalCoordinator coordinator;

    @BeforeEach
    void setUp() {
        gateway = new InMemoryApprovalGateway();
        coordinator = new DefaultApprovalCoordinator(gateway);
    }

    private ExecutionContext contextWith(ApprovalPolicy policy) {
        return RuntimeFixtures.preparedContext(RuntimeFixtures.invocation(),
                RuntimeFixtures.policiesWith(policy), false);
    }

    @Test
    @DisplayName("automatic policy involves no human and registers nothing")
    void approvesAutomatically() {
        StepVerifier.create(coordinator.coordinate(contextWith(ApprovalPolicy.AUTOMATIC)))
                .assertNext(decision -> {
                    assertThat(decision.status())
                            .isEqualTo(ApprovalCoordinator.ApprovalStatus.NOT_REQUIRED);
                    assertThat(decision.permitsExecution()).isTrue();
                })
                .verifyComplete();

        assertThat(gateway.pending()).isEmpty();
    }

    @Test
    @DisplayName("a manual request resumes the moment a reviewer decides, without polling")
    void resumesOnApproval() throws Exception {
        ApprovalPolicy manual = new ApprovalPolicy(ApprovalPolicy.Mode.MANUAL, null,
                Duration.ofSeconds(5), Set.of());

        CompletableFuture<ApprovalCoordinator.ApprovalDecision> pending =
                coordinator.coordinate(contextWith(manual)).toFuture();

        // Wait for the registration, then decide. The waiting request occupies no
        // thread while this happens — it is a suspended subscription.
        String approvalId = awaitRegistration();
        assertThat(gateway.decide(approvalId, true, "reviewer@example.com", null)).isTrue();

        ApprovalCoordinator.ApprovalDecision decision = pending.get(5, java.util.concurrent.TimeUnit.SECONDS);
        assertThat(decision.status()).isEqualTo(ApprovalCoordinator.ApprovalStatus.APPROVED);
        assertThat(decision.approver()).isEqualTo("reviewer@example.com");
        assertThat(decision.permitsExecution()).isTrue();
    }

    @Test
    @DisplayName("a rejection is distinguishable from a pending decision, because retrying differs")
    void reportsRejection() throws Exception {
        ApprovalPolicy manual = new ApprovalPolicy(ApprovalPolicy.Mode.MANUAL, null,
                Duration.ofSeconds(5), Set.of());

        CompletableFuture<ApprovalCoordinator.ApprovalDecision> pending =
                coordinator.coordinate(contextWith(manual)).toFuture();

        String approvalId = awaitRegistration();
        gateway.decide(approvalId, false, "reviewer@example.com", "too expensive");

        ApprovalCoordinator.ApprovalDecision decision =
                pending.get(5, java.util.concurrent.TimeUnit.SECONDS);
        assertThat(decision.status()).isEqualTo(ApprovalCoordinator.ApprovalStatus.REJECTED);
        assertThat(decision.reason()).isEqualTo("too expensive");
        assertThat(decision.permitsExecution()).isFalse();
    }

    @Test
    @DisplayName("nobody deciding within the wait produces a timeout, not an indefinite hang")
    void timesOut() {
        ApprovalPolicy impatient = new ApprovalPolicy(ApprovalPolicy.Mode.MANUAL, null,
                Duration.ofMillis(100), Set.of());

        StepVerifier.create(coordinator.coordinate(contextWith(impatient)))
                .assertNext(decision -> {
                    assertThat(decision.status())
                            .isEqualTo(ApprovalCoordinator.ApprovalStatus.TIMED_OUT);
                    assertThat(decision.permitsExecution()).isFalse();
                })
                .verifyComplete();
    }

    @Test
    @DisplayName("deferred mode hands back an id immediately rather than holding the caller")
    void defersWithoutWaiting() {
        ApprovalPolicy deferred = new ApprovalPolicy(ApprovalPolicy.Mode.DEFERRED, null,
                Duration.ofMinutes(30), Set.of());

        StepVerifier.create(coordinator.coordinate(contextWith(deferred)))
                .assertNext(decision -> {
                    assertThat(decision.status()).isEqualTo(ApprovalCoordinator.ApprovalStatus.PENDING);
                    assertThat(decision.approvalId()).startsWith("apr-");
                    assertThat(decision.permitsExecution()).isFalse();
                })
                .verifyComplete();

        assertThat(gateway.pending()).hasSize(1);
    }

    @Test
    @DisplayName("a cost threshold pulls an otherwise automatic request into review")
    void triggersOnCostThreshold() {
        ApprovalPolicy thresholded = new ApprovalPolicy(ApprovalPolicy.Mode.AUTOMATIC,
                new BigDecimal("10.00"), Duration.ofSeconds(5), Set.of());

        ExecutionContext context = contextWith(thresholded);
        context.preflightCostEstimate(new BigDecimal("25.00"));

        StepVerifier.create(coordinator.coordinate(context))
                .assertNext(decision -> assertThat(decision.status())
                        .isEqualTo(ApprovalCoordinator.ApprovalStatus.PENDING))
                .verifyComplete();
    }

    @Test
    @DisplayName("a caller may ask for more scrutiny than policy requires, and never for less")
    void honoursCallerRequestedApproval() {
        var invocation = com.enterprise.ai.runtime.common.model.ChatInvocation.builder()
                .promptId("customer-summary")
                .approval(new com.enterprise.ai.runtime.common.model.ChatInvocation
                        .ApprovalOptions(true, "releasing customer data"))
                .build();

        ExecutionContext context = RuntimeFixtures.preparedContext(invocation,
                RuntimeFixtures.policiesWith(ApprovalPolicy.AUTOMATIC), false);

        StepVerifier.create(coordinator.coordinate(context))
                .assertNext(decision -> assertThat(decision.status())
                        .isEqualTo(ApprovalCoordinator.ApprovalStatus.PENDING))
                .verifyComplete();

        assertThat(gateway.pending().get(0).reason()).isEqualTo("releasing customer data");
    }

    @Test
    @DisplayName("a second decision on the same approval is refused rather than silently overwriting")
    void refusesDuplicateDecision() {
        ExecutionContext context = contextWith(new ApprovalPolicy(ApprovalPolicy.Mode.DEFERRED,
                null, Duration.ofMinutes(5), Set.of()));
        String approvalId = coordinator.coordinate(context).block().approvalId();

        assertThat(gateway.decide(approvalId, true, "first@example.com", null)).isTrue();
        assertThat(gateway.decide(approvalId, false, "second@example.com", "changed my mind")).isFalse();
    }

    private String awaitRegistration() throws InterruptedException {
        for (int attempt = 0; attempt < 100; attempt++) {
            var pending = gateway.pending();
            if (!pending.isEmpty()) {
                return pending.get(0).approvalId();
            }
            Thread.sleep(20);
        }
        throw new AssertionError("no approval was registered");
    }
}
