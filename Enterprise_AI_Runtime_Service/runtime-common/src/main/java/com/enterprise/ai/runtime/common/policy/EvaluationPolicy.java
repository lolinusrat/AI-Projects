package com.enterprise.ai.runtime.common.policy;

import java.time.Duration;
import java.util.List;

/**
 * What is measured about a response, and whether the measurement is allowed to
 * block it.
 *
 * <p>The split between synchronous and asynchronous is the whole design. Cheap,
 * deterministic, safety-critical checks — does it match the schema, are the
 * citations real, is it grounded in the retrieved documents — run inline and can
 * refuse a response. Expensive quality scoring, including LLM-as-judge, runs
 * after the caller has their answer, because adding a second model call to the
 * critical path doubles latency and cost to produce a number nobody reads
 * synchronously.
 *
 * @param synchronousChecks  checks that run inline and may block the response
 * @param asynchronousChecks checks that run after the response is returned
 * @param sampleRate         fraction of requests the asynchronous checks run on, 0.0–1.0
 * @param minimumScore       score below which a synchronous evaluation fails; null disables the gate
 * @param blockBelowMinimum  whether falling below {@code minimumScore} refuses the response
 * @param timeout            how long synchronous evaluation gets before it is abandoned
 */
public record EvaluationPolicy(
        List<Check> synchronousChecks,
        List<Check> asynchronousChecks,
        double sampleRate,
        Double minimumScore,
        boolean blockBelowMinimum,
        Duration timeout) {

    public static final EvaluationPolicy DISABLED =
            new EvaluationPolicy(List.of(), List.of(), 0.0d, null, false, Duration.ofSeconds(2));

    public EvaluationPolicy {
        synchronousChecks = synchronousChecks == null ? List.of() : List.copyOf(synchronousChecks);
        asynchronousChecks = asynchronousChecks == null ? List.of() : List.copyOf(asynchronousChecks);
        timeout = timeout == null ? Duration.ofSeconds(2) : timeout;
        if (sampleRate < 0.0d || sampleRate > 1.0d) {
            throw new IllegalArgumentException("sampleRate must be between 0.0 and 1.0, was " + sampleRate);
        }
    }

    public boolean hasSynchronousChecks() {
        return !synchronousChecks.isEmpty();
    }

    public boolean hasAsynchronousChecks() {
        return !asynchronousChecks.isEmpty() && sampleRate > 0.0d;
    }

    /** What can be measured. Implementations live in the evaluation service. */
    public enum Check {

        /** Does the output parse against the caller's response schema. */
        SCHEMA_VALIDATION,

        /** Is every claim supported by the retrieved context. */
        GROUNDEDNESS,

        /** Do the cited sources exist in the retrieved set. */
        CITATION_VALIDATION,

        /** A model-graded quality score. */
        QUALITY_SCORE,

        /** Full LLM-as-judge rubric scoring. */
        LLM_AS_JUDGE,

        /** Record the response against a standing benchmark set. */
        BENCHMARK
    }
}
