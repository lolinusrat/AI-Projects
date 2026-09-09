package com.enterprise.ai.guardrail.common.result;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.context.RequestIdentity;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Phase;
import com.enterprise.ai.guardrail.common.decision.Severity;
import com.enterprise.ai.guardrail.common.evidence.Evidence;
import com.enterprise.ai.guardrail.common.policy.PolicyCoordinates;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The service's answer for one phase of one request.
 *
 * <p>What the aggregator produces, what the API serialises, and what the audit
 * writer persists — one shape for all three, so that the decision reported to the
 * caller and the decision written to the audit trail cannot diverge. They are the
 * same object.
 *
 * @param requestId    the Runtime Service's request identifier
 * @param phase        which side of inference this covers
 * @param decision     the aggregated verdict
 * @param severity     the most serious finding behind it
 * @param results      every detector's individual conclusion, including clean ones
 * @param redactedText the payload with offending spans removed, when redacting
 * @param coordinates  exactly which published policy produced this
 * @param evaluatedAt  when the evaluation completed
 * @param duration     total wall-clock time
 * @param timings      per-stage breakdown
 * @param degraded     whether some detector did not complete
 */
public record GuardrailEvaluation(
        String requestId,
        Phase phase,
        Decision decision,
        Severity severity,
        List<GuardrailResult> results,
        String redactedText,
        PolicyCoordinates coordinates,
        Instant evaluatedAt,
        Duration duration,
        Map<String, Duration> timings,
        boolean degraded) {

    public GuardrailEvaluation {
        Objects.requireNonNull(requestId, "requestId");
        Objects.requireNonNull(phase, "phase");
        decision = decision == null ? Decision.ALLOW : decision;
        severity = severity == null ? Severity.INFO : severity;
        results = results == null ? List.of() : List.copyOf(results);
        evaluatedAt = evaluatedAt == null ? Instant.now() : evaluatedAt;
        duration = duration == null ? Duration.ZERO : duration;
        timings = timings == null ? Map.of() : Map.copyOf(timings);
    }

    /** Whether execution may proceed. */
    public boolean allowed() {
        return decision.permitsExecution();
    }

    /** Every piece of evidence, across all detectors. */
    public List<Evidence> evidence() {
        return results.stream().flatMap(result -> result.evidence().stream()).toList();
    }

    /** The results that proposed something other than allow. */
    public List<GuardrailResult> violations() {
        return results.stream()
                .filter(result -> result.completed() && result.decision().isActionable())
                .toList();
    }

    /** The checks that fired, distinct and sorted, for the caller's error body. */
    public List<String> violatedChecks() {
        return violations().stream()
                .map(result -> result.check().name())
                .distinct()
                .sorted()
                .toList();
    }

    /**
     * Caller-safe explanations of what fired.
     *
     * <p>Detector messages only, never evidence reasons. Evidence reasons are
     * written for an internal reviewer and can name what was found — "the response
     * states 3 figures that appear in no supplied source". A detector message is
     * written for the caller, and the caller may be an end user whose request was
     * refused; telling them precisely which pattern matched is a free tuning oracle
     * for anyone probing the filter.
     */
    public List<String> reasons() {
        return violations().stream()
                .map(GuardrailResult::message)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
    }

    /** Detectors that were asked to run and did not complete. */
    public List<GuardrailResult> failures() {
        return results.stream().filter(GuardrailResult::failedToComplete).toList();
    }

    /** Whether any detector reported a check at or above {@code threshold}. */
    public boolean reaches(Severity threshold) {
        return severity.atLeast(threshold);
    }

    /** The result for one check, if it ran. */
    public java.util.Optional<GuardrailResult> resultFor(GuardrailCheck check) {
        return results.stream().filter(result -> result.check() == check).findFirst();
    }

    /** An allow with nothing found, for a phase the profile has no work for. */
    public static GuardrailEvaluation allow(RequestIdentity identity, Phase phase,
                                            PolicyCoordinates coordinates) {
        return new GuardrailEvaluation(identity.requestId(), phase, Decision.ALLOW, Severity.INFO,
                List.of(), null, coordinates, Instant.now(), Duration.ZERO, Map.of(), false);
    }
}
