package com.enterprise.ai.runtime.orchestration;

import com.enterprise.ai.runtime.common.context.ExecutionContext;
import com.enterprise.ai.runtime.common.exception.RuntimeServiceException;
import com.enterprise.ai.runtime.common.inference.InferenceResult;
import com.enterprise.ai.runtime.common.model.CallerIdentity;
import com.enterprise.ai.runtime.common.model.ChatInvocation;
import com.enterprise.ai.runtime.common.model.ChatOutcome;
import com.enterprise.ai.runtime.common.model.StreamChunk;
import com.enterprise.ai.runtime.common.spi.InferenceExecutor;
import com.enterprise.ai.runtime.common.spi.StageObserver;
import java.time.Clock;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.SignalType;

/**
 * Coordinates the execution of one request.
 *
 * <p>This class sequences: pre-inference pipeline, inference, post-inference
 * processing. It holds no business logic of its own — it does not know what a
 * guardrail is, what a budget means, or how a prompt is composed. Every decision
 * lives in a stage or in {@link PostInferenceProcessor}, which is what keeps this
 * readable as the pipeline grows and what lets a new stage be added without
 * touching it.
 *
 * <h2>Blocking and streaming</h2>
 *
 * <p>Both paths run the same pre-inference pipeline and the same post-inference
 * processing. The difference is only where the text comes from, and one
 * unavoidable asymmetry: on the streaming path, deltas have already reached the
 * caller by the time output guardrails run. See {@link #stream} for what that
 * means and why it is handled the way it is.
 */
public class RequestOrchestrator {

    private static final Logger log = LoggerFactory.getLogger(RequestOrchestrator.class);

    private static final String STAGE_INFERENCE = "inference";
    private static final String OUTCOME_SUCCESS = "success";
    private static final String OUTCOME_CANCELLED = "cancelled";

    private final ExecutionPipeline pipeline;
    private final InferenceExecutor inference;
    private final PostInferenceProcessor postInference;
    private final StageObserver observer;
    private final Clock clock;

    public RequestOrchestrator(ExecutionPipeline pipeline, InferenceExecutor inference,
                               PostInferenceProcessor postInference, StageObserver observer,
                               Clock clock) {
        this.pipeline = pipeline;
        this.inference = inference;
        this.postInference = postInference;
        this.observer = observer == null ? StageObserver.NO_OP : observer;
        this.clock = clock == null ? Clock.systemUTC() : clock;
    }

    /**
     * Executes a request and returns the completed response.
     *
     * @param invocation the validated request
     * @param caller     who is asking
     * @return the outcome
     */
    public Mono<ChatOutcome> execute(ChatInvocation invocation, CallerIdentity caller) {
        ExecutionContext context = new ExecutionContext(caller, invocation, false, clock);

        return pipeline.run(context)
                .then(Mono.defer(() -> resolveOutcome(context)))
                .flatMap(outcome -> postInference.process(context, outcome))
                .doOnSuccess(outcome -> observer.onRequestCompleted(context, context.elapsed(),
                        OUTCOME_SUCCESS))
                .onErrorResume(failure -> handleFailure(context, failure));
    }

    /**
     * Produces the text to process: either the cached answer or a fresh inference
     * call.
     */
    private Mono<ChatOutcome> resolveOutcome(ExecutionContext context) {
        return context.shortCircuitOutcome()
                .map(Mono::just)
                .orElseGet(() -> runInference(context));
    }

    private Mono<ChatOutcome> runInference(ExecutionContext context) {
        long startedAt = System.nanoTime();
        Object token = observer.onStageStarted(context, STAGE_INFERENCE);

        return inference.execute(context)
                .map(result -> toOutcome(context, result))
                .doOnSuccess(ignored -> {
                    java.time.Duration elapsed = java.time.Duration.ofNanos(System.nanoTime() - startedAt);
                    context.recordTiming(STAGE_INFERENCE, elapsed);
                    observer.onStageCompleted(context, STAGE_INFERENCE, elapsed, token);
                })
                .doOnError(failure -> {
                    java.time.Duration elapsed = java.time.Duration.ofNanos(System.nanoTime() - startedAt);
                    context.recordTiming(STAGE_INFERENCE, elapsed);
                    observer.onStageFailed(context, STAGE_INFERENCE, elapsed, failure, token);
                });
    }

    private ChatOutcome toOutcome(ExecutionContext context, InferenceResult result) {
        return new ChatOutcome(
                result.content(),
                result.structuredJson(),
                result.provider(),
                result.model(),
                context.requirePolicies().modelProfile().name(),
                context.requirePrompt().version(),
                result.usage(),
                result.cost(),
                result.finishReason(),
                false,
                null,
                context.metadata());
    }

    /**
     * Streams a response.
     *
     * <h2>The honest limitation</h2>
     *
     * <p>Output guardrails cannot recall text that has already been sent. By the
     * time the last token arrives, every earlier delta is rendered on someone's
     * screen. There are three possible designs and each gives something up:
     * buffer the whole response and lose streaming's only benefit; check
     * incrementally and pay a guardrail call per chunk; or stream, check at the
     * end, and refuse to send the terminal event if the check fails.
     *
     * <p>This implementation takes the third. On a violation the stream ends with
     * an error rather than a {@code final} event, so the SDK raises the same typed
     * exception a blocking call would have raised, the response is never
     * completed, and the usage ledger records the violation. What the caller has
     * already rendered is not retracted, and no design can retract it — so a use
     * case that genuinely cannot tolerate a partial unsafe response should not be
     * on the streaming endpoint, which is why the routing policy can forbid
     * streaming per profile.
     *
     * @param invocation the validated request
     * @param caller     who is asking
     * @return cold flux of chunks, ending with one terminal chunk
     */
    public Flux<StreamChunk> stream(ChatInvocation invocation, CallerIdentity caller) {
        ExecutionContext context = new ExecutionContext(caller, invocation, true, clock);

        StringBuilder accumulated = new StringBuilder();
        AtomicReference<StreamChunk.Terminal> terminal = new AtomicReference<>();
        AtomicBoolean completed = new AtomicBoolean(false);

        return pipeline.run(context)
                .thenMany(Flux.defer(() -> streamBody(context, accumulated, terminal)))
                .concatWith(Flux.defer(() -> finish(context, accumulated, terminal, completed)))
                .onErrorResume(failure -> recordStreamFailure(context, failure))
                .doFinally(signal -> onStreamTerminated(context, signal, completed));
    }

    /** The cached answer as a single delta, or a live stream from the gateway. */
    private Flux<StreamChunk> streamBody(ExecutionContext context, StringBuilder accumulated,
                                         AtomicReference<StreamChunk.Terminal> terminal) {
        if (context.isShortCircuited()) {
            ChatOutcome cached = context.shortCircuitOutcome().orElseThrow();
            accumulated.append(cached.content());
            terminal.set(new StreamChunk.Terminal(cached.usage(), cached.cost(),
                    cached.finishReason(), cached.provider(), cached.model(), cached.metadata()));
            return Flux.just(new StreamChunk.Delta(cached.content()));
        }

        return inference.stream(context)
                .handle((chunk, sink) -> {
                    if (chunk instanceof StreamChunk.Delta delta) {
                        accumulated.append(delta.text());
                        sink.next(delta);
                    } else if (chunk instanceof StreamChunk.Terminal end) {
                        // Held back rather than forwarded: it is only emitted once
                        // post-inference processing has approved the full response.
                        terminal.set(end);
                    }
                });
    }

    /**
     * Runs post-inference processing once the body is complete, then emits the
     * terminal chunk.
     */
    private Flux<StreamChunk> finish(ExecutionContext context, StringBuilder accumulated,
                                     AtomicReference<StreamChunk.Terminal> terminal,
                                     AtomicBoolean completed) {
        StreamChunk.Terminal end = terminal.get();
        if (end == null) {
            // The gateway ended the stream without a final event. Emit a
            // well-formed terminal chunk anyway so subscribers see an ending
            // rather than silence, and record that accounting is missing.
            log.warn("stream for request {} ended without a final event", context.requestId());
            end = StreamChunk.Terminal.empty();
            context.putMetadata("stream", "no_final_event");
        }

        ChatOutcome outcome = toStreamOutcome(context, accumulated.toString(), end);
        StreamChunk.Terminal resolved = end;

        return postInference.process(context, outcome)
                .doOnSuccess(processed -> completed.set(true))
                .flatMapMany(processed -> Flux.just(withScore(resolved, processed)));
    }

    private ChatOutcome toStreamOutcome(ExecutionContext context, String content,
                                        StreamChunk.Terminal end) {
        return new ChatOutcome(content, null, end.provider(), end.model(),
                context.requirePolicies().modelProfile().name(),
                context.requirePrompt().version(),
                end.usage(), end.cost(), end.finishReason(),
                context.isShortCircuited(), null, context.metadata());
    }

    /** Carries an evaluation score and any redaction metadata onto the terminal chunk. */
    private StreamChunk.Terminal withScore(StreamChunk.Terminal terminal, ChatOutcome processed) {
        java.util.Map<String, String> metadata = new java.util.LinkedHashMap<>(terminal.metadata());
        if (processed.evaluationScore() != null) {
            metadata.put("evaluationScore", String.valueOf(processed.evaluationScore()));
        }
        return new StreamChunk.Terminal(terminal.usage(), terminal.cost(), terminal.finishReason(),
                terminal.provider(), terminal.model(), metadata);
    }

    // ------------------------------------------------------------- failure paths

    private Mono<ChatOutcome> handleFailure(ExecutionContext context, Throwable failure) {
        String errorType = errorTypeOf(failure);
        observer.onRequestCompleted(context, context.elapsed(), errorType);
        return postInference.recordFailure(context, errorType, failure)
                .then(Mono.error(failure));
    }

    private Flux<StreamChunk> recordStreamFailure(ExecutionContext context, Throwable failure) {
        String errorType = errorTypeOf(failure);
        observer.onRequestCompleted(context, context.elapsed(), errorType);
        return postInference.recordFailure(context, errorType, failure)
                .thenMany(Flux.error(failure));
    }

    /**
     * Records a cancelled stream.
     *
     * <p>A caller who disconnects mid-stream has still spent tokens, and those
     * tokens are billed by the provider whether or not anyone read them. Without
     * this the ledger would show nothing for the request and the spend would
     * arrive on an invoice with no row to attribute it to — which is the specific
     * failure that makes streaming workloads impossible to explain.
     */
    private void onStreamTerminated(ExecutionContext context, SignalType signal, AtomicBoolean completed) {
        if (signal != SignalType.CANCEL || completed.get()) {
            return;
        }
        log.debug("stream cancelled by the caller for request {}", context.requestId());
        observer.onRequestCompleted(context, context.elapsed(), OUTCOME_CANCELLED);
        postInference.recordFailure(context, OUTCOME_CANCELLED, null).subscribe();
    }

    private String errorTypeOf(Throwable failure) {
        return failure instanceof RuntimeServiceException typed ? typed.errorType() : "internal_error";
    }
}
