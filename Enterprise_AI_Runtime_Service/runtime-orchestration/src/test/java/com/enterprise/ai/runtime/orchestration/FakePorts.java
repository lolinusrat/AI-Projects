package com.enterprise.ai.runtime.orchestration;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.evaluation.EvaluationOutcome;
import com.enterprise.ai.runtime.common.guardrail.GuardrailDecision;
import com.enterprise.ai.runtime.common.inference.InferenceResult;
import com.enterprise.ai.runtime.common.model.ChatOutcome;
import com.enterprise.ai.runtime.common.model.Cost;
import com.enterprise.ai.runtime.common.model.FinishReason;
import com.enterprise.ai.runtime.common.model.StreamChunk;
import com.enterprise.ai.runtime.common.model.TokenUsage;
import com.enterprise.ai.runtime.common.policy.RuntimePolicies;
import com.enterprise.ai.runtime.common.prompt.ComposedPrompt;
import com.enterprise.ai.runtime.common.prompt.PromptDefinition;
import com.enterprise.ai.runtime.common.spi.ApprovalCoordinator;
import com.enterprise.ai.runtime.common.spi.BudgetEnforcer;
import com.enterprise.ai.runtime.common.spi.ContextBuilder;
import com.enterprise.ai.runtime.common.spi.EvaluationExecutor;
import com.enterprise.ai.runtime.common.spi.GuardrailExecutor;
import com.enterprise.ai.runtime.common.spi.InferenceExecutor;
import com.enterprise.ai.runtime.common.spi.PolicyResolver;
import com.enterprise.ai.runtime.common.spi.PromptComposer;
import com.enterprise.ai.runtime.common.spi.PromptResolver;
import com.enterprise.ai.runtime.common.spi.ResponseCache;
import com.enterprise.ai.runtime.common.spi.RuntimeEventPublisher;
import com.enterprise.ai.runtime.common.spi.UsageReporter;
import com.enterprise.ai.runtime.common.retrieval.RetrievedContext;
import com.enterprise.ai.runtime.common.testing.RuntimeFixtures;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Hand-written stand-ins for every port the orchestrator drives.
 *
 * <p>Hand-written rather than mocked. These tests are about <em>sequence</em> —
 * did inference run after guardrails, did usage get written when a stream was
 * cancelled — and a mocking framework's verification order API expresses that far
 * less clearly than a counter that anyone can read. These fakes also record what
 * happened, which is exactly what the assertions need.
 */
final class FakePorts {

    private FakePorts() {
    }

    static PromptResolver promptResolver() {
        return context -> Mono.just(RuntimeFixtures.prompt());
    }

    static PolicyResolver policyResolver(RuntimePolicies policies) {
        return context -> Mono.just(policies);
    }

    static ContextBuilder contextBuilder() {
        return context -> Mono.just(RetrievedContext.EMPTY);
    }

    static PromptComposer promptComposer() {
        return context -> Mono.just(RuntimeFixtures.composedPrompt());
    }

    /** A cache that always misses, and counts how often it was asked to store. */
    static final class RecordingCache implements ResponseCache {

        final AtomicInteger lookups = new AtomicInteger();
        final AtomicInteger stores = new AtomicInteger();
        private final ChatOutcome hit;

        RecordingCache(ChatOutcome hit) {
            this.hit = hit;
        }

        @Override
        public Mono<ChatOutcome> lookup(ExecutionContext context) {
            lookups.incrementAndGet();
            return hit == null ? Mono.empty() : Mono.just(hit);
        }

        @Override
        public Mono<Void> store(ExecutionContext context, ChatOutcome outcome) {
            stores.incrementAndGet();
            return Mono.empty();
        }

        @Override
        public String key(ExecutionContext context) {
            return "test-key";
        }
    }

    /** Records how many times each guardrail phase ran, and what it decided. */
    static final class ScriptedGuardrails implements GuardrailExecutor {

        final AtomicInteger inputCalls = new AtomicInteger();
        final AtomicInteger outputCalls = new AtomicInteger();
        private final GuardrailDecision inputDecision;
        private final GuardrailDecision outputDecision;

        ScriptedGuardrails(GuardrailDecision inputDecision, GuardrailDecision outputDecision) {
            this.inputDecision = inputDecision;
            this.outputDecision = outputDecision;
        }

        static ScriptedGuardrails allowing() {
            return new ScriptedGuardrails(
                    GuardrailDecision.allow(GuardrailDecision.Phase.INPUT),
                    GuardrailDecision.allow(GuardrailDecision.Phase.OUTPUT));
        }

        @Override
        public Mono<GuardrailDecision> evaluateInput(ExecutionContext context) {
            inputCalls.incrementAndGet();
            return Mono.just(inputDecision);
        }

        @Override
        public Mono<GuardrailDecision> evaluateOutput(ExecutionContext context, String output) {
            outputCalls.incrementAndGet();
            return Mono.just(outputDecision);
        }
    }

    static BudgetEnforcer permissiveBudget() {
        return new BudgetEnforcer() {
            @Override
            public Mono<Void> enforce(ExecutionContext context) {
                return Mono.empty();
            }

            @Override
            public Mono<Void> settle(ExecutionContext context, TokenUsage usage, Cost cost) {
                return Mono.empty();
            }
        };
    }

    static BudgetEnforcer refusingBudget() {
        return new BudgetEnforcer() {
            @Override
            public Mono<Void> enforce(ExecutionContext context) {
                return Mono.error(new com.enterprise.ai.runtime.common.exception.BudgetExceededException(
                        "tenant:acme:2026-08", new BigDecimal("412.50"),
                        new BigDecimal("400.00"), "cost"));
            }

            @Override
            public Mono<Void> settle(ExecutionContext context, TokenUsage usage, Cost cost) {
                return Mono.empty();
            }
        };
    }

    static ApprovalCoordinator automaticApproval() {
        return context -> Mono.just(ApprovalCoordinator.ApprovalDecision.notRequired());
    }

    /** Counts inference calls and serves a scripted answer, blocking or streamed. */
    static final class ScriptedInference implements InferenceExecutor {

        final AtomicInteger calls = new AtomicInteger();
        final AtomicBoolean cancelled = new AtomicBoolean();
        private final String answer;
        private final List<String> deltas;

        ScriptedInference(String answer, List<String> deltas) {
            this.answer = answer;
            this.deltas = deltas;
        }

        static ScriptedInference answering(String answer) {
            return new ScriptedInference(answer, List.of(answer));
        }

        @Override
        public Mono<InferenceResult> execute(ExecutionContext context) {
            calls.incrementAndGet();
            InferenceResult result = new InferenceResult(answer, null, "anthropic", "claude-opus-5",
                    new TokenUsage(100, 20, 0),
                    new Cost(new BigDecimal("0.01"), new BigDecimal("0.02"), "USD"),
                    FinishReason.STOP, Map.of());
            context.addTokenUsage(result.usage());
            context.addCost(result.cost());
            return Mono.just(result);
        }

        @Override
        public Flux<StreamChunk> stream(ExecutionContext context) {
            calls.incrementAndGet();
            StreamChunk.Terminal terminal = new StreamChunk.Terminal(
                    new TokenUsage(100, 20, 0),
                    new Cost(new BigDecimal("0.01"), new BigDecimal("0.02"), "USD"),
                    FinishReason.STOP, "anthropic", "claude-opus-5", Map.of());

            return Flux.<StreamChunk>fromIterable(deltas.stream()
                            .map(text -> (StreamChunk) new StreamChunk.Delta(text)).toList())
                    .concatWith(Mono.fromSupplier(() -> {
                        context.addTokenUsage(terminal.usage());
                        context.addCost(terminal.cost());
                        return terminal;
                    }))
                    .doOnCancel(() -> cancelled.set(true));
        }
    }

    /** A stream that never terminates, for cancellation tests. */
    static InferenceExecutor endlessStream(AtomicBoolean cancelled) {
        return new InferenceExecutor() {
            @Override
            public Mono<InferenceResult> execute(ExecutionContext context) {
                return Mono.never();
            }

            @Override
            public Flux<StreamChunk> stream(ExecutionContext context) {
                return Flux.interval(java.time.Duration.ofMillis(20))
                        .map(tick -> (StreamChunk) new StreamChunk.Delta("chunk-" + tick))
                        .doOnCancel(() -> cancelled.set(true));
            }
        };
    }

    static EvaluationExecutor noEvaluation() {
        return new EvaluationExecutor() {
            @Override
            public Mono<EvaluationOutcome> evaluateSynchronously(ExecutionContext context, String output) {
                return Mono.just(EvaluationOutcome.NOT_EVALUATED);
            }

            @Override
            public Mono<Void> evaluateAsynchronously(ExecutionContext context, String output) {
                return Mono.empty();
            }
        };
    }

    static EvaluationExecutor scoring(double score) {
        return new EvaluationExecutor() {
            @Override
            public Mono<EvaluationOutcome> evaluateSynchronously(ExecutionContext context, String output) {
                return Mono.just(new EvaluationOutcome(score, true, List.of(), false));
            }

            @Override
            public Mono<Void> evaluateAsynchronously(ExecutionContext context, String output) {
                return Mono.empty();
            }
        };
    }

    /** Records every ledger write, so a test can assert failures are recorded too. */
    static final class RecordingUsage implements UsageReporter {

        final List<String> outcomes = java.util.Collections.synchronizedList(new ArrayList<>());

        @Override
        public Mono<Void> record(ExecutionContext context, ChatOutcome outcome) {
            outcomes.add("success");
            return Mono.empty();
        }

        @Override
        public Mono<Void> recordFailure(ExecutionContext context, String errorType, Throwable failure) {
            outcomes.add(errorType);
            return Mono.empty();
        }
    }

    static RuntimeEventPublisher silentEvents() {
        return event -> Mono.empty();
    }

    static ComposedPrompt composed() {
        return RuntimeFixtures.composedPrompt();
    }

    static PromptDefinition prompt() {
        return RuntimeFixtures.prompt();
    }
}
