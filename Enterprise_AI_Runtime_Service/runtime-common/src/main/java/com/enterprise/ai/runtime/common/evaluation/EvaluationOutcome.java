package com.enterprise.ai.runtime.common.evaluation;

import com.enterprise.ai.runtime.common.policy.EvaluationPolicy;
import java.util.List;
import java.util.Map;

/**
 * What synchronous evaluation concluded about a response.
 *
 * @param score    aggregate score, 0.0–1.0; null when no check produced one
 * @param passed   whether the response may be returned
 * @param results  per-check results
 * @param blocking whether a failure here is configured to refuse the response
 */
public record EvaluationOutcome(
        Double score,
        boolean passed,
        List<CheckResult> results,
        boolean blocking) {

    public static final EvaluationOutcome NOT_EVALUATED =
            new EvaluationOutcome(null, true, List.of(), false);

    public EvaluationOutcome {
        results = results == null ? List.of() : List.copyOf(results);
    }

    /** The checks that failed, for the error body when evaluation blocks a response. */
    public List<String> failedChecks() {
        return results.stream().filter(result -> !result.passed())
                .map(result -> result.check().name()).toList();
    }

    /**
     * One check's verdict.
     *
     * @param check   which check ran
     * @param passed  whether it passed
     * @param score   its own score, 0.0–1.0; null for pass/fail checks
     * @param detail  what to record about it
     * @param context extra annotations, e.g. the citations that could not be matched
     */
    public record CheckResult(
            EvaluationPolicy.Check check,
            boolean passed,
            Double score,
            String detail,
            Map<String, String> context) {

        public CheckResult {
            context = context == null ? Map.of() : Map.copyOf(context);
        }

        public static CheckResult pass(EvaluationPolicy.Check check, Double score) {
            return new CheckResult(check, true, score, null, Map.of());
        }

        public static CheckResult fail(EvaluationPolicy.Check check, String detail) {
            return new CheckResult(check, false, 0.0d, detail, Map.of());
        }
    }
}
