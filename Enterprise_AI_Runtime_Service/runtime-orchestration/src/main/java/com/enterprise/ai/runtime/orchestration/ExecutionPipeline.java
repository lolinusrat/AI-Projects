package com.enterprise.ai.runtime.orchestration;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.spi.StageObserver;
import java.time.Duration;
import java.util.Comparator;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Runs the pre-inference stages in order, timing and observing each.
 *
 * <p>Separated from {@link RequestOrchestrator} so that sequencing is one small
 * testable thing. A test can assert the pipeline stops at the first failure, or
 * that a short-circuit skips the rest, without constructing an inference
 * executor, a gateway or a usage reporter.
 *
 * <p>Stages run <strong>sequentially</strong>, not concurrently, and that is not
 * a missed optimisation. Each stage depends on what the previous one wrote:
 * policy resolution needs the resolved prompt to know which profile applies,
 * composition needs the retrieved context, the cache key needs both. The only
 * genuinely independent pair is retrieval and guardrails, and running those in
 * parallel would mean sending a prompt to a retrieval store before checking
 * whether it was an injection attempt.
 */
public class ExecutionPipeline {

    private static final Logger log = LoggerFactory.getLogger(ExecutionPipeline.class);

    private final List<ExecutionStage> stages;
    private final StageObserver observer;

    public ExecutionPipeline(List<ExecutionStage> stages, StageObserver observer) {
        // Sorted once, at construction. Sorting per request would burn CPU on the
        // hot path to reproduce an answer that cannot change.
        this.stages = stages.stream()
                .sorted(Comparator.comparingInt(ExecutionStage::order))
                .toList();
        this.observer = observer == null ? StageObserver.NO_OP : observer;
    }

    /** The stages, in the order they will run. Exposed so a test can pin the sequence. */
    public List<ExecutionStage> stages() {
        return stages;
    }

    /**
     * Runs every applicable stage.
     *
     * @param context the request in flight
     * @return completes when the pipeline finishes, or errors at the first failure
     */
    public Mono<Void> run(ExecutionContext context) {
        return Flux.fromIterable(stages)
                // concatMap, not flatMap: concatMap preserves order and does not
                // subscribe to the next stage until the previous completes.
                .concatMap(stage -> runStage(stage, context))
                .then();
    }

    private Mono<Void> runStage(ExecutionStage stage, ExecutionContext context) {
        return Mono.defer(() -> {
            // Re-evaluated at execution time rather than filtered up front: a
            // stage's applicability depends on what earlier stages wrote — the
            // cache stage short-circuits, and everything after it must see that.
            if (context.isShortCircuited() && !stage.appliesTo(context)) {
                observer.onStageSkipped(context, stage.name(), "short_circuited");
                return Mono.empty();
            }
            if (!stage.appliesTo(context)) {
                observer.onStageSkipped(context, stage.name(), "not_applicable");
                return Mono.empty();
            }

            long startedAt = System.nanoTime();
            Object token = observer.onStageStarted(context, stage.name());

            return stage.execute(context)
                    .doOnSuccess(ignored -> complete(stage, context, startedAt, token))
                    .doOnError(failure -> fail(stage, context, startedAt, token, failure));
        });
    }

    private void complete(ExecutionStage stage, ExecutionContext context, long startedAt, Object token) {
        Duration elapsed = Duration.ofNanos(System.nanoTime() - startedAt);
        context.recordTiming(stage.name(), elapsed);
        observer.onStageCompleted(context, stage.name(), elapsed, token);
    }

    private void fail(ExecutionStage stage, ExecutionContext context, long startedAt,
                      Object token, Throwable failure) {
        Duration elapsed = Duration.ofNanos(System.nanoTime() - startedAt);
        context.recordTiming(stage.name(), elapsed);
        observer.onStageFailed(context, stage.name(), elapsed, failure, token);
        log.debug("stage {} failed for request {}: {}", stage.name(), context.requestId(),
                failure.toString());
    }
}
