package com.enterprise.ai.runtime.orchestration;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.model.ChatOutcome;
import com.enterprise.ai.runtime.common.model.Cost;
import com.enterprise.ai.runtime.common.model.FinishReason;
import com.enterprise.ai.runtime.common.model.TokenUsage;
import com.enterprise.ai.runtime.common.spi.StageObserver;
import com.enterprise.ai.runtime.common.testing.RuntimeFixtures;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

class ExecutionPipelineTest {

    /** A stage that records that it ran, at a chosen position. */
    private static ExecutionStage recording(String name, int order, List<String> log) {
        return recording(name, order, log, true, null);
    }

    private static ExecutionStage recording(String name, int order, List<String> log,
                                            boolean applies, RuntimeException failure) {
        return new ExecutionStage() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public int order() {
                return order;
            }

            @Override
            public boolean appliesTo(ExecutionContext context) {
                return applies;
            }

            @Override
            public Mono<Void> execute(ExecutionContext context) {
                log.add(name);
                return failure == null ? Mono.empty() : Mono.error(failure);
            }
        };
    }

    @Test
    @DisplayName("stages run in declared order, whatever order the beans arrive in")
    void sortsByDeclaredOrder() {
        // Sequence is a correctness property, not a wiring accident: policy cannot
        // resolve before the prompt names a profile.
        List<String> ran = new ArrayList<>();
        ExecutionPipeline pipeline = new ExecutionPipeline(List.of(
                recording("third", 300, ran),
                recording("first", 100, ran),
                recording("second", 200, ran)), StageObserver.NO_OP);

        assertThat(pipeline.stages()).extracting(ExecutionStage::name)
                .containsExactly("first", "second", "third");

        StepVerifier.create(pipeline.run(RuntimeFixtures.freshContext())).verifyComplete();
        assertThat(ran).containsExactly("first", "second", "third");
    }

    @Test
    @DisplayName("the pipeline stops at the first failure")
    void stopsAtFirstFailure() {
        List<String> ran = new ArrayList<>();
        ExecutionPipeline pipeline = new ExecutionPipeline(List.of(
                recording("first", 100, ran),
                recording("second", 200, ran, true, new IllegalStateException("stage failed")),
                recording("third", 300, ran)), StageObserver.NO_OP);

        StepVerifier.create(pipeline.run(RuntimeFixtures.freshContext()))
                .verifyError(IllegalStateException.class);

        assertThat(ran).containsExactly("first", "second");
    }

    @Test
    @DisplayName("a stage that does not apply is skipped and recorded as skipped")
    void skipsInapplicableStages() {
        List<String> ran = new ArrayList<>();
        List<String> skipped = new ArrayList<>();

        StageObserver observer = new StageObserver() {
            @Override
            public void onStageSkipped(ExecutionContext context, String stage, String reason) {
                skipped.add(stage + ":" + reason);
            }
        };

        ExecutionPipeline pipeline = new ExecutionPipeline(List.of(
                recording("first", 100, ran),
                recording("optional", 200, ran, false, null)), observer);

        StepVerifier.create(pipeline.run(RuntimeFixtures.freshContext())).verifyComplete();

        assertThat(ran).containsExactly("first");
        // A stage that silently stops appearing looks identical to one that was
        // never configured.
        assertThat(skipped).containsExactly("optional:not_applicable");
    }

    @Test
    @DisplayName("applicability is re-evaluated per stage, so a short circuit is visible downstream")
    void reevaluatesApplicabilityAfterShortCircuit() {
        List<String> ran = new ArrayList<>();

        ExecutionStage shortCircuiting = new ExecutionStage() {
            @Override
            public String name() {
                return "cache";
            }

            @Override
            public int order() {
                return 100;
            }

            @Override
            public Mono<Void> execute(ExecutionContext context) {
                ran.add("cache");
                context.shortCircuit(new ChatOutcome("cached", null, "anthropic", "m",
                        "enterprise-chat", "v3.1", TokenUsage.ZERO, Cost.ZERO_USD,
                        FinishReason.STOP, true, null, Map.of()));
                return Mono.empty();
            }
        };

        ExecutionStage afterCache = new ExecutionStage() {
            @Override
            public String name() {
                return "budget";
            }

            @Override
            public int order() {
                return 200;
            }

            @Override
            public boolean appliesTo(ExecutionContext context) {
                return !context.isShortCircuited();
            }

            @Override
            public Mono<Void> execute(ExecutionContext context) {
                ran.add("budget");
                return Mono.empty();
            }
        };

        ExecutionPipeline pipeline =
                new ExecutionPipeline(List.of(shortCircuiting, afterCache), StageObserver.NO_OP);

        StepVerifier.create(pipeline.run(RuntimeFixtures.freshContext())).verifyComplete();

        assertThat(ran).containsExactly("cache");
    }

    @Test
    @DisplayName("every stage's duration is recorded, which is what makes latency diagnosable")
    void recordsTimings() {
        List<String> ran = new ArrayList<>();
        ExecutionContext context = RuntimeFixtures.freshContext();

        new ExecutionPipeline(List.of(
                recording("first", 100, ran),
                recording("second", 200, ran)), StageObserver.NO_OP)
                .run(context).block();

        assertThat(context.timings()).containsOnlyKeys("first", "second");
        assertThat(context.timings().values())
                .allSatisfy(duration -> assertThat(duration).isGreaterThanOrEqualTo(Duration.ZERO));
    }

    @Test
    @DisplayName("a failing stage is still timed and reported to the observer")
    void observesFailures() {
        List<String> observed = new ArrayList<>();
        StageObserver observer = new StageObserver() {
            @Override
            public void onStageCompleted(ExecutionContext context, String stage,
                                         Duration duration, Object token) {
                observed.add("completed:" + stage);
            }

            @Override
            public void onStageFailed(ExecutionContext context, String stage, Duration duration,
                                      Throwable failure, Object token) {
                observed.add("failed:" + stage);
            }
        };

        ExecutionContext context = RuntimeFixtures.freshContext();
        new ExecutionPipeline(List.of(
                recording("ok", 100, new ArrayList<>()),
                recording("boom", 200, new ArrayList<>(), true, new IllegalStateException("x"))),
                observer).run(context).onErrorResume(failure -> Mono.empty()).block();

        assertThat(observed).containsExactly("completed:ok", "failed:boom");
        assertThat(context.timings()).containsKey("boom");
    }

    @Test
    void handlesAnEmptyPipeline() {
        StepVerifier.create(new ExecutionPipeline(List.of(), StageObserver.NO_OP)
                .run(RuntimeFixtures.freshContext())).verifyComplete();
    }

    @Test
    @DisplayName("a null observer is replaced by the no-op rather than causing a null check everywhere")
    void toleratesANullObserver() {
        List<String> ran = new ArrayList<>();
        StepVerifier.create(new ExecutionPipeline(List.of(recording("only", 100, ran)), null)
                .run(RuntimeFixtures.freshContext())).verifyComplete();
        assertThat(ran).containsExactly("only");
    }
}
