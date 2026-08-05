package com.enterprise.ai.control.common.spec;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.validation.ValidationResult;
import java.time.Duration;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * What is measured about a response, and whether the measurement may block it.
 *
 * <p>The split between synchronous and asynchronous is the whole design, and it
 * is governed rather than left to the runtime. Cheap deterministic checks —
 * schema, citations, groundedness — run inline and can refuse a response.
 * Expensive quality scoring, including LLM-as-judge, runs after the caller has
 * their answer, because a second model call on the critical path doubles latency
 * and cost to produce a number nobody reads synchronously.
 *
 * <p>Putting {@link Check#LLM_AS_JUDGE} in the synchronous list is therefore a
 * rejected specification, not a slow one.
 *
 * @param description        what this policy is for
 * @param synchronousChecks  run inline; may block the response
 * @param asynchronousChecks run after the response is returned
 * @param sampleRate         fraction of requests the asynchronous checks run on, 0.0–1.0
 * @param minimumScore       score below which a synchronous evaluation fails; null disables the gate
 * @param blockBelowMinimum  whether falling below {@code minimumScore} refuses the response
 * @param timeout            how long synchronous evaluation gets before it is abandoned
 * @param benchmarkDatasets  standing datasets responses are recorded against
 */
public record EvaluationPolicySpec(
        String description,
        Set<Check> synchronousChecks,
        Set<Check> asynchronousChecks,
        double sampleRate,
        Double minimumScore,
        boolean blockBelowMinimum,
        Duration timeout,
        List<String> benchmarkDatasets) implements ConfigurationSpec {

    /**
     * Checks too expensive to run on the critical path.
     *
     * <p>Both require at least one additional model call. Neither is forbidden —
     * they are forbidden <em>synchronously</em>.
     */
    private static final Set<Check> ASYNCHRONOUS_ONLY =
            EnumSet.of(Check.LLM_AS_JUDGE, Check.BENCHMARK);

    public EvaluationPolicySpec {
        synchronousChecks = synchronousChecks == null ? Set.of() : Set.copyOf(synchronousChecks);
        asynchronousChecks = asynchronousChecks == null ? Set.of() : Set.copyOf(asynchronousChecks);
        timeout = timeout == null ? Duration.ofSeconds(2) : timeout;
        benchmarkDatasets = benchmarkDatasets == null ? List.of() : List.copyOf(benchmarkDatasets);
    }

    @Override
    public ConfigurationKind kind() {
        return ConfigurationKind.EVALUATION_POLICY;
    }

    @Override
    public void validate(ValidationResult result) {
        result.addIf(synchronousChecks.isEmpty() && asynchronousChecks.isEmpty(),
                        "spec.synchronousChecks", "an evaluation policy with no checks measures nothing")
                .addIf(sampleRate < 0.0d || sampleRate > 1.0d, "spec.sampleRate",
                        "sampleRate must be between 0.0 and 1.0")
                .addIf(!asynchronousChecks.isEmpty() && sampleRate == 0.0d, "spec.sampleRate",
                        "asynchronous checks are declared but sampleRate is 0.0, so none will ever run")
                .addIf(minimumScore != null && (minimumScore < 0.0d || minimumScore > 1.0d),
                        "spec.minimumScore", "minimumScore must be between 0.0 and 1.0")
                .addIf(blockBelowMinimum && minimumScore == null, "spec.minimumScore",
                        "blockBelowMinimum is set but there is no minimumScore to fall below")
                .addIf(timeout.isNegative() || timeout.isZero(), "spec.timeout",
                        "timeout must be positive")
                .addIf(timeout.toSeconds() > 10, "spec.timeout",
                        "a synchronous evaluation timeout above 10s is added to every request's latency")
                .addIf(!benchmarkDatasets.isEmpty() && !asynchronousChecks.contains(Check.BENCHMARK),
                        "spec.benchmarkDatasets",
                        "benchmark datasets are listed but the BENCHMARK check is not enabled");

        for (Check check : synchronousChecks) {
            result.addIf(ASYNCHRONOUS_ONLY.contains(check), "spec.synchronousChecks",
                    check + " needs a further model call and must not run on the critical path;"
                            + " move it to asynchronousChecks");
        }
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
