package com.enterprise.ai.runtime.common;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.enterprise.ai.runtime.common.evaluation.EvaluationOutcome;
import com.enterprise.ai.runtime.common.exception.ApprovalRequiredException;
import com.enterprise.ai.runtime.common.exception.ErrorType;
import com.enterprise.ai.runtime.common.exception.EvaluationException;
import com.enterprise.ai.runtime.common.exception.InvalidRequestException;
import com.enterprise.ai.runtime.common.exception.PolicyViolationException;
import com.enterprise.ai.runtime.common.exception.PromptNotFoundException;
import com.enterprise.ai.runtime.common.exception.RetrievalException;
import com.enterprise.ai.runtime.common.guardrail.GuardrailDecision;
import com.enterprise.ai.runtime.common.inference.InferenceResult;
import com.enterprise.ai.runtime.common.model.ChatInvocation;
import com.enterprise.ai.runtime.common.model.ChatOutcome;
import com.enterprise.ai.runtime.common.model.Cost;
import com.enterprise.ai.runtime.common.model.FinishReason;
import com.enterprise.ai.runtime.common.model.Message;
import com.enterprise.ai.runtime.common.model.Role;
import com.enterprise.ai.runtime.common.model.StreamChunk;
import com.enterprise.ai.runtime.common.model.TokenEstimator;
import com.enterprise.ai.runtime.common.model.TokenUsage;
import com.enterprise.ai.runtime.common.policy.ApprovalPolicy;
import com.enterprise.ai.runtime.common.policy.BudgetPolicy;
import com.enterprise.ai.runtime.common.policy.EvaluationPolicy;
import com.enterprise.ai.runtime.common.policy.GuardrailPolicy;
import com.enterprise.ai.runtime.common.policy.RoutingPolicy;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import com.enterprise.ai.runtime.common.prompt.ComposedPrompt;
import com.enterprise.ai.runtime.common.retrieval.RetrievedContext;
import com.enterprise.ai.runtime.common.spi.ApprovalCoordinator;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class DomainModelTest {

    @Nested
    class Outcomes {

        private final ChatOutcome outcome = new ChatOutcome("answer", "{\"a\":1}", "anthropic",
                "claude-opus-5", "enterprise-chat", "v3.1", new TokenUsage(100, 20, 10),
                new Cost(new BigDecimal("0.01"), new BigDecimal("0.02"), "USD"),
                FinishReason.STOP, false, null, Map.of("provider", "anthropic"));

        @Test
        void carriesScoreAndRedaction() {
            assertThat(outcome.withEvaluationScore(0.87d).evaluationScore()).isEqualTo(0.87d);
            assertThat(outcome.withContent("[redacted]").content()).isEqualTo("[redacted]");
            // Everything else survives the copy.
            assertThat(outcome.withContent("x").promptVersion()).isEqualTo("v3.1");
        }

        @Test
        void defaultsNullFields() {
            ChatOutcome sparse = new ChatOutcome("text", null, null, null, null, null,
                    null, null, null, false, null, null);

            assertThat(sparse.usage()).isEqualTo(TokenUsage.ZERO);
            assertThat(sparse.cost()).isEqualTo(Cost.ZERO_USD);
            assertThat(sparse.finishReason()).isEqualTo(FinishReason.UNKNOWN);
            assertThat(sparse.metadata()).isEmpty();
        }
    }

    @Nested
    class Streaming {

        @Test
        void deltaNeverHoldsNullText() {
            assertThat(new StreamChunk.Delta(null).text()).isEmpty();
        }

        @Test
        void terminalDefaultsAccounting() {
            StreamChunk.Terminal empty = StreamChunk.Terminal.empty();

            assertThat(empty.usage()).isEqualTo(TokenUsage.ZERO);
            assertThat(empty.cost()).isEqualTo(Cost.ZERO_USD);
            assertThat(empty.finishReason()).isEqualTo(FinishReason.UNKNOWN);
        }

        @Test
        @DisplayName("the chunk hierarchy is sealed, so a new variant cannot be silently ignored")
        void isSealed() {
            assertThat(StreamChunk.class.isSealed()).isTrue();
            assertThat(StreamChunk.class.getPermittedSubclasses())
                    .containsExactlyInAnyOrder(StreamChunk.Delta.class, StreamChunk.Terminal.class);
        }
    }

    @Nested
    class Prompts {

        @Test
        @DisplayName("user text is extractable, which is what guardrails inspect")
        void separatesUserTextFromFraming() {
            ComposedPrompt prompt = new ComposedPrompt("You are careful.", List.of(
                    Message.user("first question"),
                    Message.assistant("first answer"),
                    Message.user("second question")));

            assertThat(prompt.userText()).isEqualTo("first question\nsecond question");
            assertThat(prompt.userText()).doesNotContain("You are careful.");
            assertThat(prompt.fullText()).contains("You are careful.").contains("first answer");
        }

        @Test
        void supportsCopyOnWriteEdits() {
            ComposedPrompt original = new ComposedPrompt("system", List.of(Message.user("a")));

            assertThat(original.withMessage(Message.user("b")).messages()).hasSize(2);
            assertThat(original.withSystem("new").system()).isEqualTo("new");
            // The original is untouched.
            assertThat(original.messages()).hasSize(1);
        }

        @Test
        void parsesRolesTolerantly() {
            assertThat(Role.parse("system")).isEqualTo(Role.SYSTEM);
            assertThat(Role.parse("ASSISTANT")).isEqualTo(Role.ASSISTANT);
            // Unknown roles are treated as untrusted user content, never as
            // operator instruction.
            assertThat(Role.parse("root")).isEqualTo(Role.USER);
            assertThat(Role.parse(null)).isEqualTo(Role.USER);
        }

        @Test
        void parsesFinishReasonsTolerantly() {
            assertThat(FinishReason.parse("stop")).isEqualTo(FinishReason.STOP);
            assertThat(FinishReason.parse("something_new")).isEqualTo(FinishReason.UNKNOWN);
            assertThat(FinishReason.parse(null)).isEqualTo(FinishReason.UNKNOWN);
        }
    }

    @Nested
    class Retrieval {

        @Test
        @DisplayName("the fingerprint changes when the corpus is re-indexed")
        void fingerprintsTheRetrievedSet() {
            RetrievedContext v1 = new RetrievedContext(List.of(
                    new RetrievedContext.RetrievedDocument("d1", "v1", "text", 1d, "s", Map.of())),
                    10, false, "vector");
            RetrievedContext v2 = new RetrievedContext(List.of(
                    new RetrievedContext.RetrievedDocument("d1", "v2", "text", 1d, "s", Map.of())),
                    10, false, "vector");

            assertThat(v1.fingerprint()).isNotEqualTo(v2.fingerprint());
            assertThat(RetrievedContext.EMPTY.fingerprint()).isEqualTo("none");
            assertThat(RetrievedContext.EMPTY.isEmpty()).isTrue();
        }

        @Test
        void defaultsDocumentFields() {
            var document = new RetrievedContext.RetrievedDocument("d", null, null, 0d, null, null);

            assertThat(document.version()).isEqualTo("0");
            assertThat(document.content()).isEmpty();
            assertThat(document.metadata()).isEmpty();
        }
    }

    @Nested
    class Tokens {

        private final TokenEstimator estimator = new TokenEstimator();

        @Test
        void estimatesRoughly() {
            assertThat(estimator.estimate(null)).isZero();
            assertThat(estimator.estimate("")).isZero();
            // Four characters per token, padded for text that tokenises worse.
            assertThat(estimator.estimate("a".repeat(400))).isBetween(100, 130);
        }

        @Test
        void includesPerMessageOverhead() {
            int bare = estimator.estimate("hello");
            int framed = estimator.estimatePrompt(null, List.of(Message.user("hello")));

            assertThat(framed).isGreaterThan(bare);
        }
    }

    @Nested
    class Policies {

        @Test
        @DisplayName("a period-stamped counter key rolls over without a reset job")
        void buildsPeriodStampedCounterKeys() {
            var limit = new BudgetPolicy.BudgetLimit(BudgetPolicy.BudgetScope.TENANT,
                    BudgetPolicy.BudgetPeriod.MONTHLY, new BigDecimal("100"), null, "USD");

            assertThat(limit.counterKey("app", "acme", "alice", "2026-08"))
                    .isEqualTo("tenant:acme:2026-08");
            assertThat(limit.currency()).isEqualTo("USD");
        }

        @Test
        void addressesEachScope() {
            for (BudgetPolicy.BudgetScope scope : BudgetPolicy.BudgetScope.values()) {
                var limit = new BudgetPolicy.BudgetLimit(scope, BudgetPolicy.BudgetPeriod.DAILY,
                        null, 100L, "USD");
                assertThat(limit.counterKey("app", "acme", "alice", "2026-08-05"))
                        .startsWith(scope.name().toLowerCase(java.util.Locale.ROOT));
            }
            // An anonymous caller still addresses a stable key.
            var userScoped = new BudgetPolicy.BudgetLimit(BudgetPolicy.BudgetScope.USER,
                    BudgetPolicy.BudgetPeriod.DAILY, null, 1L, "USD");
            assertThat(userScoped.counterKey("app", "acme", null, "d")).contains("anonymous");
        }

        @Test
        @DisplayName("a limit setting neither ceiling is a configuration mistake, refused at construction")
        void rejectsAToothlessLimit() {
            assertThatThrownBy(() -> new BudgetPolicy.BudgetLimit(
                    BudgetPolicy.BudgetScope.TENANT, BudgetPolicy.BudgetPeriod.MONTHLY,
                    null, null, "USD"))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void reportsWhichChecksAreConfigured() {
            assertThat(GuardrailPolicy.DISABLED.hasInputChecks()).isFalse();
            assertThat(GuardrailPolicy.DISABLED.hasOutputChecks()).isFalse();
            assertThat(GuardrailPolicy.DISABLED.allowsTrafficWhenUnavailable()).isFalse();

            var configured = new GuardrailPolicy(List.of(GuardrailPolicy.Check.PII),
                    List.of(GuardrailPolicy.Check.CONTENT_SAFETY),
                    GuardrailPolicy.FailureMode.BLOCK, Duration.ofSeconds(1), true);
            assertThat(configured.hasInputChecks()).isTrue();
            assertThat(configured.hasOutputChecks()).isTrue();
            assertThat(configured.allowsTrafficWhenUnavailable()).isTrue();
        }

        @Test
        @DisplayName("asynchronous evaluation needs both checks and a non-zero sample rate")
        void requiresASampleRateForAsyncEvaluation() {
            var unsampled = new EvaluationPolicy(List.of(),
                    List.of(EvaluationPolicy.Check.QUALITY_SCORE), 0.0d, null, false, null);
            assertThat(unsampled.hasAsynchronousChecks()).isFalse();

            var sampled = new EvaluationPolicy(List.of(),
                    List.of(EvaluationPolicy.Check.QUALITY_SCORE), 0.1d, null, false, null);
            assertThat(sampled.hasAsynchronousChecks()).isTrue();
        }

        @Test
        void rejectsAnImpossibleSampleRate() {
            assertThatThrownBy(() -> new EvaluationPolicy(List.of(), List.of(), 1.5d,
                    null, false, null)).isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void appliesRoutingDefaults() {
            RoutingPolicy defaults = RoutingPolicy.defaultFor("enterprise-chat");

            assertThat(defaults.requestTimeout()).isEqualTo(Duration.ofSeconds(60));
            assertThat(defaults.hasFallback()).isFalse();
            assertThat(new RoutingPolicy("p", "cheap-batch", null, 1, true).hasFallback()).isTrue();
            assertThatThrownBy(() -> new RoutingPolicy("p", null, null, 0, true))
                    .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        @DisplayName("a caller may add scrutiny; there is no way to remove it")
        void approvalCanOnlyBeTightenedByCallers() {
            ApprovalPolicy automatic = ApprovalPolicy.AUTOMATIC;

            assertThat(automatic.requiresApproval("uc", null, false)).isFalse();
            assertThat(automatic.requiresApproval("uc", null, true)).isTrue();

            var triggered = new ApprovalPolicy(ApprovalPolicy.Mode.AUTOMATIC,
                    new BigDecimal("10"), Duration.ofSeconds(5), Set.of("high-risk"));
            assertThat(triggered.requiresApproval("high-risk", null, false)).isTrue();
            assertThat(triggered.requiresApproval("uc", new BigDecimal("50"), false)).isTrue();
            assertThat(triggered.requiresApproval("uc", new BigDecimal("1"), false)).isFalse();
        }

        @Test
        @DisplayName("an aggregate fills every unset policy with a safe default")
        void appliesAggregateDefaults() {
            var policies = new RuntimePolicies(
                    new com.enterprise.ai.runtime.common.policy.ModelProfile("p", 100, 1000,
                            null, null, true, true, Set.of()),
                    null, null, null, null, null, null, null);

            assertThat(policies.budget()).isEqualTo(BudgetPolicy.UNLIMITED);
            assertThat(policies.guardrail()).isEqualTo(GuardrailPolicy.DISABLED);
            assertThat(policies.evaluation()).isEqualTo(EvaluationPolicy.DISABLED);
            assertThat(policies.approval().mode()).isEqualTo(ApprovalPolicy.Mode.AUTOMATIC);
            assertThat(policies.cache().enabled()).isFalse();
            assertThat(policies.version()).isEqualTo("unversioned");
        }

        @Test
        @DisplayName("an enabled cache with no ttl is refused rather than caching forever")
        void rejectsAnEnabledCacheWithNoTtl() {
            assertThatThrownBy(() -> new RuntimePolicies.CachePolicy(true, Duration.ZERO, false))
                    .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    class Decisions {

        @Test
        void describesGuardrailOutcomes() {
            var finding = new GuardrailDecision.Finding(GuardrailPolicy.Check.PII,
                    GuardrailDecision.Severity.HIGH, "email present", "regex", 0.6d);

            var blocked = GuardrailDecision.block(GuardrailDecision.Phase.INPUT, List.of(finding));
            assertThat(blocked.allowed()).isFalse();
            assertThat(blocked.violatedChecks()).containsExactly("PII");
            assertThat(blocked.reasons()).containsExactly("email present");
            assertThat(blocked.hasFindings()).isTrue();

            var redacted = GuardrailDecision.redact(GuardrailDecision.Phase.OUTPUT,
                    List.of(finding), "[redacted]");
            assertThat(redacted.allowed()).isTrue();
            assertThat(redacted.redacted()).isEqualTo("[redacted]");

            assertThat(GuardrailDecision.allow(GuardrailDecision.Phase.INPUT).evaluated()).isTrue();
            assertThat(GuardrailDecision.notEvaluated(GuardrailDecision.Phase.INPUT).evaluated())
                    .isFalse();
        }

        @Test
        void describesEvaluationOutcomes() {
            var failure = EvaluationOutcome.CheckResult.fail(
                    EvaluationPolicy.Check.SCHEMA_VALIDATION, "missing field");
            var outcome = new EvaluationOutcome(0.4d, false, List.of(
                    EvaluationOutcome.CheckResult.pass(EvaluationPolicy.Check.GROUNDEDNESS, 0.8d),
                    failure), true);

            assertThat(outcome.failedChecks()).containsExactly("SCHEMA_VALIDATION");
            assertThat(EvaluationOutcome.NOT_EVALUATED.passed()).isTrue();
            assertThat(EvaluationOutcome.NOT_EVALUATED.blocking()).isFalse();
        }

        @Test
        void describesApprovalDecisions() {
            assertThat(ApprovalCoordinator.ApprovalDecision.notRequired().permitsExecution()).isTrue();
            assertThat(ApprovalCoordinator.ApprovalDecision.approved("a", "who").permitsExecution())
                    .isTrue();
            assertThat(ApprovalCoordinator.ApprovalDecision.rejected("a", "who", "why")
                    .permitsExecution()).isFalse();
            assertThat(ApprovalCoordinator.ApprovalDecision.pending("a").permitsExecution()).isFalse();
            assertThat(ApprovalCoordinator.ApprovalDecision.timedOut("a").permitsExecution()).isFalse();
        }
    }

    @Nested
    class Failures {

        @Test
        void carriesTypedDetail() {
            assertThat(PromptNotFoundException.notApproved("p", "v1").details())
                    .containsEntry("reason", "not_approved");
            assertThat(PolicyViolationException.streamingNotPermitted("cheap-batch").errorType())
                    .isEqualTo(ErrorType.POLICY_VIOLATION);
            assertThat(PolicyViolationException.regionNotPermitted("sovereign-only", "us-east")
                    .getMessage()).contains("us-east");
            assertThat(InvalidRequestException.conflictingInstruction().getMessage())
                    .contains("mutually exclusive");
            assertThat(InvalidRequestException.noInstruction().getMessage()).contains("promptId");
            assertThat(InvalidRequestException.missingVariables("p", List.of("a", "b"))
                    .getMessage()).contains("a, b");
            assertThat(ApprovalRequiredException.timedOut("apr-1").details())
                    .containsEntry("status", "timed_out");
            assertThat(new RetrievalException("vector", "down", true, null).retryable()).isTrue();
        }

        @Test
        void describesBlockingEvaluationFailures() {
            var blocked = EvaluationException.blocked(new EvaluationOutcome(0.2d, false,
                    List.of(EvaluationOutcome.CheckResult.fail(
                            EvaluationPolicy.Check.CITATION_VALIDATION, "fabricated source")),
                    true));

            assertThat(blocked.errorType()).isEqualTo(ErrorType.EVALUATION_ERROR);
            assertThat(blocked.details()).containsKey("failedChecks");
            assertThat(blocked.getMessage()).contains("CITATION_VALIDATION");
        }
    }

    @Nested
    class Requests {

        @Test
        void distinguishesReferencesFromLiteralText() {
            assertThat(ChatInvocation.builder().promptId("p").build().isPromptReference()).isTrue();
            assertThat(ChatInvocation.builder().promptText("t").build().isPromptReference()).isFalse();
            assertThat(ChatInvocation.builder().promptId(" ").build().isPromptReference()).isFalse();
        }

        @Test
        void defaultsOptionalStructures() {
            ChatInvocation minimal = ChatInvocation.builder().promptId("p").build();

            assertThat(minimal.variables()).isEmpty();
            assertThat(minimal.history()).isEmpty();
            assertThat(minimal.retrieval()).isEqualTo(ChatInvocation.RetrievalOptions.DISABLED);
            assertThat(minimal.approval()).isEqualTo(ChatInvocation.ApprovalOptions.NOT_REQUIRED);
            assertThat(minimal.cacheOptOut()).isFalse();
            assertThat(minimal.evaluationRequested()).isFalse();
        }

        @Test
        void mapsInferenceResultDefaults() {
            var sparse = new InferenceResult("text", null, null, null, null, null, null, null);

            assertThat(sparse.usage()).isEqualTo(TokenUsage.ZERO);
            assertThat(sparse.cost()).isEqualTo(Cost.ZERO_USD);
            assertThat(sparse.finishReason()).isEqualTo(FinishReason.UNKNOWN);
            assertThat(sparse.metadata()).isEmpty();
        }
    }
}
