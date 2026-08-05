package com.enterprise.ai.runtime.orchestration;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.exception.BudgetExceededException;
import com.enterprise.ai.runtime.common.exception.GuardrailViolationException;
import com.enterprise.ai.runtime.common.guardrail.GuardrailDecision;
import com.enterprise.ai.runtime.common.model.ChatOutcome;
import com.enterprise.ai.runtime.common.model.Cost;
import com.enterprise.ai.runtime.common.model.FinishReason;
import com.enterprise.ai.runtime.common.model.StreamChunk;
import com.enterprise.ai.runtime.common.model.TokenUsage;
import com.enterprise.ai.runtime.common.policy.GuardrailPolicy;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import com.enterprise.ai.runtime.common.spi.InferenceExecutor;
import com.enterprise.ai.runtime.common.spi.StageObserver;
import com.enterprise.ai.runtime.common.testing.RuntimeFixtures;
import com.enterprise.ai.runtime.orchestration.stage.ApprovalStage;
import com.enterprise.ai.runtime.orchestration.stage.BudgetStage;
import com.enterprise.ai.runtime.orchestration.stage.InputGuardrailStage;
import com.enterprise.ai.runtime.orchestration.stage.PolicyResolutionStage;
import com.enterprise.ai.runtime.orchestration.stage.PromptCompositionStage;
import com.enterprise.ai.runtime.orchestration.stage.PromptResolutionStage;
import com.enterprise.ai.runtime.orchestration.stage.ResponseCacheLookupStage;
import com.enterprise.ai.runtime.orchestration.stage.RetrievalStage;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;

class RequestOrchestratorTest {

    private static final GuardrailPolicy CHECKING_BOTH = new GuardrailPolicy(
            List.of(GuardrailPolicy.Check.PROMPT_INJECTION),
            List.of(GuardrailPolicy.Check.CONTENT_SAFETY),
            GuardrailPolicy.FailureMode.BLOCK, Duration.ofSeconds(1), false);

    /** Assembles a real pipeline from fake ports. */
    private static Fixture fixture(RuntimePolicies policies,
                                   FakePorts.ScriptedGuardrails guardrails,
                                   FakePorts.RecordingCache cache,
                                   InferenceExecutor inference,
                                   com.enterprise.ai.runtime.common.spi.BudgetEnforcer budget,
                                   com.enterprise.ai.runtime.common.spi.EvaluationExecutor evaluation) {

        FakePorts.RecordingUsage usage = new FakePorts.RecordingUsage();
        var events = FakePorts.silentEvents();

        List<ExecutionStage> stages = List.of(
                new PromptResolutionStage(FakePorts.promptResolver()),
                new PolicyResolutionStage(FakePorts.policyResolver(policies)),
                new RetrievalStage(FakePorts.contextBuilder()),
                new PromptCompositionStage(FakePorts.promptComposer()),
                new ResponseCacheLookupStage(cache),
                new InputGuardrailStage(guardrails, events),
                new BudgetStage(budget, events),
                new ApprovalStage(FakePorts.automaticApproval(), events));

        ExecutionPipeline pipeline = new ExecutionPipeline(stages, StageObserver.NO_OP);
        PostInferenceProcessor post = new PostInferenceProcessor(guardrails, evaluation, cache,
                budget, usage, StageObserver.NO_OP);

        return new Fixture(new RequestOrchestrator(pipeline, inference, post,
                StageObserver.NO_OP, Clock.systemUTC()), usage);
    }

    private record Fixture(RequestOrchestrator orchestrator, FakePorts.RecordingUsage usage) {
    }

    // ------------------------------------------------------------------ blocking

    @Test
    @DisplayName("a successful request returns the answer with its governance metadata")
    void executesHappyPath() {
        var inference = FakePorts.ScriptedInference.answering("The account is in good standing.");
        Fixture fixture = fixture(RuntimeFixtures.policies(), FakePorts.ScriptedGuardrails.allowing(),
                new FakePorts.RecordingCache(null), inference, FakePorts.permissiveBudget(),
                FakePorts.noEvaluation());

        StepVerifier.create(fixture.orchestrator().execute(
                        RuntimeFixtures.invocation(), RuntimeFixtures.caller()))
                .assertNext(outcome -> {
                    assertThat(outcome.content()).isEqualTo("The account is in good standing.");
                    assertThat(outcome.promptVersion()).isEqualTo("v3.1");
                    assertThat(outcome.modelProfile()).isEqualTo("enterprise-chat");
                    assertThat(outcome.provider()).isEqualTo("anthropic");
                    assertThat(outcome.usage().totalTokens()).isEqualTo(120);
                    assertThat(outcome.cost().totalCost()).isEqualByComparingTo("0.03");
                })
                .verifyComplete();

        assertThat(fixture.usage().outcomes).containsExactly("success");
    }

    @Test
    @DisplayName("a blocked prompt never reaches the model")
    void guardrailBlockPreventsInference() {
        // The whole point of checking input before inference: a refused prompt
        // must cost nothing.
        var guardrails = new FakePorts.ScriptedGuardrails(
                GuardrailDecision.block(GuardrailDecision.Phase.INPUT,
                        List.of(new GuardrailDecision.Finding(GuardrailPolicy.Check.PROMPT_INJECTION,
                                GuardrailDecision.Severity.CRITICAL, "instruction override",
                                "clf", 0.98d))),
                GuardrailDecision.allow(GuardrailDecision.Phase.OUTPUT));

        var inference = FakePorts.ScriptedInference.answering("should never be produced");
        Fixture fixture = fixture(RuntimeFixtures.policiesWith(CHECKING_BOTH), guardrails,
                new FakePorts.RecordingCache(null), inference, FakePorts.permissiveBudget(),
                FakePorts.noEvaluation());

        StepVerifier.create(fixture.orchestrator().execute(
                        RuntimeFixtures.invocation(), RuntimeFixtures.caller()))
                .verifyError(GuardrailViolationException.class);

        assertThat(inference.calls).hasValue(0);
        // A refused request is still a request, and the ledger must show it.
        assertThat(fixture.usage().outcomes).containsExactly("guardrail_violation");
    }

    @Test
    @DisplayName("a budget refusal stops the request before it costs anything")
    void budgetRefusalPreventsInference() {
        var inference = FakePorts.ScriptedInference.answering("expensive");
        // The stage skips itself when the policy declares no limits, so the policy
        // has to carry one for the enforcer to be consulted at all.
        var capped = new com.enterprise.ai.runtime.common.policy.BudgetPolicy(
                List.of(new com.enterprise.ai.runtime.common.policy.BudgetPolicy.BudgetLimit(
                        com.enterprise.ai.runtime.common.policy.BudgetPolicy.BudgetScope.TENANT,
                        com.enterprise.ai.runtime.common.policy.BudgetPolicy.BudgetPeriod.MONTHLY,
                        new BigDecimal("400.00"), null, "USD")), true);

        Fixture fixture = fixture(RuntimeFixtures.policiesWith(capped),
                FakePorts.ScriptedGuardrails.allowing(),
                new FakePorts.RecordingCache(null), inference, FakePorts.refusingBudget(),
                FakePorts.noEvaluation());

        StepVerifier.create(fixture.orchestrator().execute(
                        RuntimeFixtures.invocation(), RuntimeFixtures.caller()))
                .verifyError(BudgetExceededException.class);

        assertThat(inference.calls).hasValue(0);
        assertThat(fixture.usage().outcomes).containsExactly("budget_exceeded");
    }

    @Test
    @DisplayName("a cache hit skips inference but is still metered")
    void cacheHitShortCircuitsButStillMeters() {
        ChatOutcome cached = new ChatOutcome("cached answer", null, "anthropic", "claude-opus-5",
                "enterprise-chat", "v3.1", new TokenUsage(50, 10, 0),
                new Cost(new BigDecimal("0.01"), new BigDecimal("0.01"), "USD"),
                FinishReason.STOP, false, null, Map.of());

        var inference = FakePorts.ScriptedInference.answering("fresh answer");
        var cache = new FakePorts.RecordingCache(cached);

        Fixture fixture = fixture(RuntimeFixtures.policiesWithCache(Duration.ofMinutes(5)),
                FakePorts.ScriptedGuardrails.allowing(), cache, inference,
                FakePorts.permissiveBudget(), FakePorts.noEvaluation());

        StepVerifier.create(fixture.orchestrator().execute(
                        RuntimeFixtures.invocation(), RuntimeFixtures.caller()))
                .assertNext(outcome -> {
                    assertThat(outcome.content()).isEqualTo("cached answer");
                    assertThat(outcome.cached()).isTrue();
                    assertThat(outcome.finishReason()).isEqualTo(FinishReason.CACHED);
                    // Cost is zeroed: replaying it would inflate chargeback by
                    // exactly the amount the cache saved.
                    assertThat(outcome.cost().totalCost()).isEqualByComparingTo("0");
                })
                .verifyComplete();

        assertThat(inference.calls).hasValue(0);
        // A cache that erases traffic from usage reports makes every spend figure
        // wrong in a direction nobody notices.
        assertThat(fixture.usage().outcomes).containsExactly("success");
        assertThat(cache.stores).hasValue(0);
    }

    @Test
    @DisplayName("an output guardrail violation withholds the answer that was already generated")
    void outputGuardrailBlocksResponse() {
        var guardrails = new FakePorts.ScriptedGuardrails(
                GuardrailDecision.allow(GuardrailDecision.Phase.INPUT),
                GuardrailDecision.block(GuardrailDecision.Phase.OUTPUT,
                        List.of(new GuardrailDecision.Finding(GuardrailPolicy.Check.CONTENT_SAFETY,
                                GuardrailDecision.Severity.CRITICAL, "unsafe content", "clf", 0.9d))));

        var cache = new FakePorts.RecordingCache(null);
        Fixture fixture = fixture(RuntimeFixtures.policiesWith(CHECKING_BOTH), guardrails, cache,
                FakePorts.ScriptedInference.answering("unsafe answer"),
                FakePorts.permissiveBudget(), FakePorts.noEvaluation());

        StepVerifier.create(fixture.orchestrator().execute(
                        RuntimeFixtures.invocation(), RuntimeFixtures.caller()))
                .verifyError(GuardrailViolationException.class);

        // Never cached: a blocked response must not be served to the next caller.
        assertThat(cache.stores).hasValue(0);
        assertThat(fixture.usage().outcomes).containsExactly("guardrail_violation");
    }

    @Test
    @DisplayName("an evaluation score reaches the response when one is produced")
    void carriesEvaluationScore() {
        Fixture fixture = fixture(RuntimeFixtures.policies(), FakePorts.ScriptedGuardrails.allowing(),
                new FakePorts.RecordingCache(null),
                FakePorts.ScriptedInference.answering("answer"),
                FakePorts.permissiveBudget(), FakePorts.scoring(0.93d));

        StepVerifier.create(fixture.orchestrator().execute(
                        RuntimeFixtures.invocation(), RuntimeFixtures.caller()))
                .assertNext(outcome -> assertThat(outcome.evaluationScore()).isEqualTo(0.93d))
                .verifyComplete();
    }

    @Test
    @DisplayName("a fresh answer is written to the cache; a cached one is not rewritten")
    void storesFreshResponses() {
        var cache = new FakePorts.RecordingCache(null);
        Fixture fixture = fixture(RuntimeFixtures.policiesWithCache(Duration.ofMinutes(5)),
                FakePorts.ScriptedGuardrails.allowing(), cache,
                FakePorts.ScriptedInference.answering("fresh"),
                FakePorts.permissiveBudget(), FakePorts.noEvaluation());

        fixture.orchestrator().execute(RuntimeFixtures.invocation(), RuntimeFixtures.caller()).block();

        assertThat(cache.lookups).hasValue(1);
        assertThat(cache.stores).hasValue(1);
    }

    // ----------------------------------------------------------------- streaming

    @Test
    @DisplayName("a stream ends with exactly one terminal chunk carrying usage and cost")
    void streamsWithTerminalAccounting() {
        var inference = new FakePorts.ScriptedInference("full answer",
                List.of("The account ", "is in good ", "standing."));

        Fixture fixture = fixture(RuntimeFixtures.policies(), FakePorts.ScriptedGuardrails.allowing(),
                new FakePorts.RecordingCache(null), inference, FakePorts.permissiveBudget(),
                FakePorts.noEvaluation());

        StepVerifier.create(fixture.orchestrator().stream(
                        RuntimeFixtures.invocation(), RuntimeFixtures.caller()))
                .assertNext(chunk -> assertThat(((StreamChunk.Delta) chunk).text()).isEqualTo("The account "))
                .assertNext(chunk -> assertThat(((StreamChunk.Delta) chunk).text()).isEqualTo("is in good "))
                .assertNext(chunk -> assertThat(((StreamChunk.Delta) chunk).text()).isEqualTo("standing."))
                .assertNext(chunk -> {
                    StreamChunk.Terminal terminal = (StreamChunk.Terminal) chunk;
                    // Without this, every streamed call is invisible to chargeback.
                    assertThat(terminal.usage().totalTokens()).isEqualTo(120);
                    assertThat(terminal.cost().totalCost()).isEqualByComparingTo("0.03");
                    assertThat(terminal.finishReason()).isEqualTo(FinishReason.STOP);
                })
                .verifyComplete();

        assertThat(fixture.usage().outcomes).containsExactly("success");
    }

    @Test
    @DisplayName("output guardrails run on the whole streamed answer, and refuse the terminal event")
    void streamOutputGuardrailWithholdsTerminalEvent() {
        // The honest limitation: deltas already sent cannot be recalled. What the
        // orchestrator can do is refuse to complete the response, so the caller
        // gets the same typed failure a blocking call would have raised.
        var guardrails = new FakePorts.ScriptedGuardrails(
                GuardrailDecision.allow(GuardrailDecision.Phase.INPUT),
                GuardrailDecision.block(GuardrailDecision.Phase.OUTPUT,
                        List.of(new GuardrailDecision.Finding(GuardrailPolicy.Check.CONTENT_SAFETY,
                                GuardrailDecision.Severity.CRITICAL, "unsafe", "clf", 0.9d))));

        var inference = new FakePorts.ScriptedInference("unsafe", List.of("part one ", "part two"));

        Fixture fixture = fixture(RuntimeFixtures.policiesWith(CHECKING_BOTH), guardrails,
                new FakePorts.RecordingCache(null), inference, FakePorts.permissiveBudget(),
                FakePorts.noEvaluation());

        StepVerifier.create(fixture.orchestrator().stream(
                        RuntimeFixtures.invocation(), RuntimeFixtures.caller()))
                .assertNext(chunk -> assertThat(chunk).isInstanceOf(StreamChunk.Delta.class))
                .assertNext(chunk -> assertThat(chunk).isInstanceOf(StreamChunk.Delta.class))
                .verifyError(GuardrailViolationException.class);

        assertThat(guardrails.outputCalls).hasValue(1);
        assertThat(fixture.usage().outcomes).containsExactly("guardrail_violation");
    }

    @Test
    @DisplayName("a cached answer streams as a single delta plus a terminal chunk")
    void streamsCachedAnswer() {
        ChatOutcome cached = new ChatOutcome("cached answer", null, "anthropic", "claude-opus-5",
                "enterprise-chat", "v3.1", new TokenUsage(50, 10, 0),
                new Cost(new BigDecimal("0.01"), new BigDecimal("0.01"), "USD"),
                FinishReason.STOP, false, null, Map.of());

        var inference = FakePorts.ScriptedInference.answering("fresh");
        Fixture fixture = fixture(RuntimeFixtures.policiesWithCache(Duration.ofMinutes(5)),
                FakePorts.ScriptedGuardrails.allowing(), new FakePorts.RecordingCache(cached),
                inference, FakePorts.permissiveBudget(), FakePorts.noEvaluation());

        StepVerifier.create(fixture.orchestrator().stream(
                        RuntimeFixtures.invocation(), RuntimeFixtures.caller()))
                .assertNext(chunk -> assertThat(((StreamChunk.Delta) chunk).text())
                        .isEqualTo("cached answer"))
                .assertNext(chunk -> assertThat(chunk).isInstanceOf(StreamChunk.Terminal.class))
                .verifyComplete();

        assertThat(inference.calls).hasValue(0);
    }

    @Test
    @DisplayName("cancelling a stream propagates to the gateway and still records the spend")
    void cancellationPropagatesAndIsRecorded() {
        // A caller who navigates away has still spent tokens. Without recording
        // them, the invoice arrives with no row to attribute it to.
        AtomicBoolean cancelled = new AtomicBoolean();
        Fixture fixture = fixture(RuntimeFixtures.policies(), FakePorts.ScriptedGuardrails.allowing(),
                new FakePorts.RecordingCache(null), FakePorts.endlessStream(cancelled),
                FakePorts.permissiveBudget(), FakePorts.noEvaluation());

        Flux<StreamChunk> stream = fixture.orchestrator()
                .stream(RuntimeFixtures.invocation(), RuntimeFixtures.caller());

        StepVerifier.create(stream.take(2))
                .expectNextCount(2)
                .verifyComplete();

        Awaitility.await().atMost(Duration.ofSeconds(5)).untilAsserted(() -> {
            assertThat(cancelled).isTrue();
            assertThat(fixture.usage().outcomes).contains("cancelled");
        });
    }

    @Test
    @DisplayName("a stream that ends without a final event still produces a well-formed ending")
    void synthesisesMissingTerminalChunk() {
        InferenceExecutor truncated = new InferenceExecutor() {
            @Override
            public reactor.core.publisher.Mono<com.enterprise.ai.runtime.common.inference.InferenceResult>
                    execute(com.enterprise.ai.runtime.common.context.ExecutionContext context) {
                return reactor.core.publisher.Mono.empty();
            }

            @Override
            public Flux<StreamChunk> stream(
                    com.enterprise.ai.runtime.common.context.ExecutionContext context) {
                // Deltas, then the connection simply ends.
                return Flux.just(new StreamChunk.Delta("partial answer"));
            }
        };

        Fixture fixture = fixture(RuntimeFixtures.policies(), FakePorts.ScriptedGuardrails.allowing(),
                new FakePorts.RecordingCache(null), truncated, FakePorts.permissiveBudget(),
                FakePorts.noEvaluation());

        StepVerifier.create(fixture.orchestrator().stream(
                        RuntimeFixtures.invocation(), RuntimeFixtures.caller()))
                .assertNext(chunk -> assertThat(chunk).isInstanceOf(StreamChunk.Delta.class))
                .assertNext(chunk -> {
                    // Subscribers see an ending rather than silence.
                    StreamChunk.Terminal terminal = (StreamChunk.Terminal) chunk;
                    assertThat(terminal.finishReason()).isEqualTo(FinishReason.UNKNOWN);
                })
                .verifyComplete();
    }
}
