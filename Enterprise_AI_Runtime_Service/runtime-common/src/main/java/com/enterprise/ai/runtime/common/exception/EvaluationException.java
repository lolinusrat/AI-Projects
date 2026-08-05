package com.enterprise.ai.runtime.common.exception;

import com.enterprise.ai.runtime.common.evaluation.EvaluationOutcome;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Synchronous evaluation refused the response, or could not complete.
 *
 * <p>Only ever raised for evaluation configured as blocking. A quality score
 * that failed to compute must never cost a caller their answer — that turns an
 * observability feature into an availability risk, which is how teams end up
 * disabling evaluation entirely.
 */
public class EvaluationException extends RuntimeServiceException {

    /** The response was produced but failed a blocking check. */
    public static EvaluationException blocked(EvaluationOutcome outcome) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("failedChecks", outcome.failedChecks());
        details.put("score", outcome.score() == null ? null : String.valueOf(outcome.score()));
        details.put("reasons", outcome.results().stream()
                .filter(result -> !result.passed())
                .map(result -> result.check().name() + ": "
                        + (result.detail() == null ? "failed" : result.detail()))
                .toList());
        return new EvaluationException(
                "the response failed blocking evaluation: " + String.join(", ", outcome.failedChecks()),
                details, null);
    }

    /** Evaluation itself failed, for a policy that treats that as fatal. */
    public static EvaluationException failed(String message, Throwable cause) {
        return new EvaluationException("evaluation could not complete: " + message,
                Map.of("reasons", java.util.List.of(message)), cause);
    }

    private EvaluationException(String message, Map<String, Object> details, Throwable cause) {
        super(ErrorType.EVALUATION_ERROR, message, details, cause);
    }
}
