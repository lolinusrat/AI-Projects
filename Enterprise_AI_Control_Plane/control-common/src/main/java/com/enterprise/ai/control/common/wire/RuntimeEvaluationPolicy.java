package com.enterprise.ai.control.common.wire;

import java.time.Duration;
import java.util.List;

/**
 * Evaluation, as the Runtime Service receives it.
 *
 * <p>Mirrors {@code com.enterprise.ai.runtime.common.policy.EvaluationPolicy}.
 *
 * <p>The benchmark dataset names in
 * {@link com.enterprise.ai.control.common.spec.EvaluationPolicySpec} are not
 * projected. The runtime records a response against a benchmark; which datasets
 * exist and what they contain is the evaluation service's concern, reached
 * through the {@code BENCHMARK} check rather than by naming files at the edge.
 *
 * @param synchronousChecks  run inline; may block the response
 * @param asynchronousChecks run after the response is returned
 * @param sampleRate         fraction of requests the asynchronous checks run on
 * @param minimumScore       score below which a synchronous evaluation fails
 * @param blockBelowMinimum  whether falling below {@code minimumScore} refuses the response
 * @param timeout            how long synchronous evaluation gets
 */
public record RuntimeEvaluationPolicy(
        List<Check> synchronousChecks,
        List<Check> asynchronousChecks,
        double sampleRate,
        Double minimumScore,
        boolean blockBelowMinimum,
        Duration timeout) {

    public RuntimeEvaluationPolicy {
        synchronousChecks = synchronousChecks == null ? List.of() : List.copyOf(synchronousChecks);
        asynchronousChecks = asynchronousChecks == null ? List.of() : List.copyOf(asynchronousChecks);
    }

    /** The runtime's evaluation check vocabulary. Constant names are wire values. */
    public enum Check {
        SCHEMA_VALIDATION,
        GROUNDEDNESS,
        CITATION_VALIDATION,
        QUALITY_SCORE,
        LLM_AS_JUDGE,
        BENCHMARK
    }
}
