package com.enterprise.ai.guardrail.common.context;

import com.enterprise.ai.guardrail.common.evidence.Evidence;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.LongAdder;

/**
 * The write side of one request's execution: what ran, what it found, how long it took.
 *
 * <h2>Why this is separate from the context</h2>
 *
 * <p>The execution context is required to be immutable, and it should be — it is
 * shared with every detector, several of which run concurrently, and a detector
 * that could mutate what a later detector sees would make the pipeline's result
 * depend on scheduling. But results and timings genuinely accumulate during
 * execution, and pretending otherwise leads to one of two bad designs: a context
 * rebuilt after every detector (so "the context" means something different in
 * each stage, and a detector holding a reference sees a stale one), or an
 * ostensibly-immutable object with a mutable list inside it, which is a lie the
 * compiler will not catch.
 *
 * <p>The honest split is this: the context is immutable and holds a reference to
 * this ledger. Detectors <em>read</em> the context — identity, payload, policy —
 * and cannot reach the ledger at all; only the executor writes to it, after a
 * detector returns. Nothing a detector does can change what another detector
 * sees, which is the property immutability was wanted for.
 *
 * <p>Thread-safe: the pipeline runs detectors on Reactor's parallel scheduler and
 * completions arrive on arbitrary threads.
 */
public final class ExecutionLedger {

    private final ConcurrentLinkedQueue<GuardrailResult> results = new ConcurrentLinkedQueue<>();
    private final ConcurrentHashMap<String, LongAdder> timingsNanos = new ConcurrentHashMap<>();
    private final long startedNanos = System.nanoTime();

    /** Records a completed detector. Called by the executor, never by a detector. */
    public void record(GuardrailResult result) {
        Objects.requireNonNull(result, "result");
        results.add(result);
        timingsNanos.computeIfAbsent(result.guardrailId(), key -> new LongAdder())
                .add(result.duration().toNanos());
    }

    /** Records time spent on something that is not a detector, such as policy resolution. */
    public void recordTiming(String stage, Duration elapsed) {
        if (stage == null || elapsed == null) {
            return;
        }
        timingsNanos.computeIfAbsent(stage, key -> new LongAdder()).add(elapsed.toNanos());
    }

    /**
     * Everything recorded so far, in completion order.
     *
     * <p>Completion order, not declaration order — detectors run concurrently, so
     * this list is genuinely non-deterministic. Anything that needs a stable order
     * (the audit record, the API response) sorts explicitly rather than relying on
     * this.
     */
    public List<GuardrailResult> results() {
        return List.copyOf(results);
    }

    /** Every piece of evidence any detector produced. */
    public List<Evidence> evidence() {
        List<Evidence> collected = new ArrayList<>();
        results.forEach(result -> collected.addAll(result.evidence()));
        return List.copyOf(collected);
    }

    /**
     * The results that found something worth acting on.
     *
     * <p>Note what this excludes: a detector that errored has no violation to
     * report, because it looked at nothing. The failure is handled separately, by
     * the aggregator, under the profile's failure mode — counting it here would
     * quietly turn a crash into a clean result.
     */
    public List<GuardrailResult> violations() {
        return results.stream()
                .filter(result -> result.completed() && result.decision().isActionable())
                .toList();
    }

    /** Detectors that were asked to run and did not produce an answer. */
    public List<GuardrailResult> failures() {
        return results.stream().filter(GuardrailResult::failedToComplete).toList();
    }

    /** Per-stage wall-clock time, for the response's timing breakdown. */
    public Map<String, Duration> timings() {
        Map<String, Duration> snapshot = new LinkedHashMap<>();
        timingsNanos.forEach((stage, nanos) -> snapshot.put(stage, Duration.ofNanos(nanos.sum())));
        return Map.copyOf(snapshot);
    }

    /** Time since this ledger was created, which is time since the request was accepted. */
    public Duration elapsed() {
        return Duration.ofNanos(System.nanoTime() - startedNanos);
    }

    /** Whether the request has used up {@code budget}. */
    public boolean hasExceeded(Duration budget) {
        return budget != null && !budget.isZero() && elapsed().compareTo(budget) > 0;
    }

    /** What remains of {@code budget}, never negative. */
    public Duration remaining(Duration budget) {
        if (budget == null || budget.isZero()) {
            return Duration.ZERO;
        }
        Duration left = budget.minus(elapsed());
        return left.isNegative() ? Duration.ZERO : left;
    }

    public boolean isEmpty() {
        return results.isEmpty();
    }
}
