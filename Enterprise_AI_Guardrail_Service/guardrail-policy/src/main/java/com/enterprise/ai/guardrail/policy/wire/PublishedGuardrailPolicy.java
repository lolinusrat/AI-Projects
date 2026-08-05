package com.enterprise.ai.guardrail.policy.wire;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The guardrail policy document as the Control Plane publishes it.
 *
 * <p>A transport shape, not a domain model. It is deliberately flat, permissive
 * and full of boxed types, because every one of those is what makes it survive a
 * Control Plane that is a version ahead of this service.
 * {@link com.enterprise.ai.guardrail.policy.GuardrailPolicyCompiler} turns it into
 * a {@link com.enterprise.ai.guardrail.common.policy.GuardrailProfile}, which is
 * the shape the rest of the service actually reasons about, and that is where
 * defaults, validation and regex compilation happen.
 *
 * <h2>Tolerant reader, on purpose</h2>
 *
 * <p>{@code @JsonIgnoreProperties(ignoreUnknown = true)} throughout, and every
 * scalar boxed so absent is distinguishable from zero. The Control Plane and this
 * service are deployed independently and the Control Plane usually leads: it will
 * publish fields for checks that do not exist here yet. A strict reader would
 * make every Control Plane release a coordinated deployment, and — much worse —
 * would fail closed on the whole policy because of one unrecognised field,
 * turning a forward-compatible addition into a service-wide outage.
 *
 * <p>The corresponding rule is that <em>absence must never be silently safe</em>.
 * A missing {@code enabled} means the check does not run, and the compiler logs
 * loudly when it drops something it did not understand; the failure mode is a
 * check that visibly did not execute, never one that appears to have passed.
 *
 * @param profileId          the profile the Runtime Service names
 * @param version            semantic version of this policy
 * @param snapshotId         the runtime-configuration snapshot it was published in
 * @param publishedAt        when the Control Plane published it
 * @param checks             per-check configuration
 * @param businessRules      enterprise rules
 * @param aggregation        {@code HIGHEST_SEVERITY} or {@code WEIGHTED}
 * @param weightedThreshold  score at which weighted aggregation acts
 * @param totalBudgetMillis  the whole evaluation's time budget
 * @param failClosed         what an internal failure means; defaults to true
 * @param evidenceRetention  {@code LOCATION_ONLY}, {@code FINGERPRINT} or {@code RAW}
 * @param maxPromptCharacters input size ceiling; zero or absent means unlimited
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record PublishedGuardrailPolicy(
        String profileId,
        String version,
        String snapshotId,
        Instant publishedAt,
        List<PublishedCheck> checks,
        List<PublishedBusinessRule> businessRules,
        String aggregation,
        Double weightedThreshold,
        Long totalBudgetMillis,
        Boolean failClosed,
        String evidenceRetention,
        Integer maxPromptCharacters) {

    /**
     * One check's configuration.
     *
     * @param check         the check name, matching {@code GuardrailCheck}
     * @param enabled       whether it runs; absent means no
     * @param mode          {@code BLOCKING} or {@code ADVISORY}
     * @param threshold     minimum severity that counts as a violation
     * @param minConfidence minimum detector confidence that counts
     * @param weight        multiplier under weighted aggregation
     * @param onViolation   {@code WARN}, {@code REDACT}, {@code REQUIRE_APPROVAL} or {@code BLOCK}
     * @param timeoutMillis this check's share of the budget
     * @param options       detector-specific tuning, passed through uninterpreted
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PublishedCheck(
            String check,
            Boolean enabled,
            String mode,
            String threshold,
            Double minConfidence,
            Double weight,
            String onViolation,
            Long timeoutMillis,
            Map<String, String> options) {
    }

    /**
     * One business rule.
     *
     * @param ruleId      stable identifier, carried into evidence
     * @param description what the rule is for, in audit-report language
     * @param phases      {@code INPUT}, {@code OUTPUT}, or both
     * @param condition   when it fires
     * @param severity    how serious a match is
     * @param onMatch     what a match proposes
     * @param mode        whether a match can change the decision
     * @param message     caller-safe explanation
     * @param enabled     whether the rule runs
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PublishedBusinessRule(
            String ruleId,
            String description,
            Set<String> phases,
            PublishedCondition condition,
            String severity,
            String onMatch,
            String mode,
            String message,
            Boolean enabled) {
    }

    /**
     * A condition, as a flat tagged union.
     *
     * <p>Flat with unused fields left null, rather than Jackson polymorphic
     * subtypes. Polymorphic deserialisation driven by a {@code type} field in
     * untrusted-adjacent JSON is a well-worn deserialisation-gadget vector, and
     * the whole point of the condition algebra is that a published policy cannot
     * cause this service to do anything it was not built to do. A flat record with
     * a string tag the compiler switches on has no such surface: the worst a
     * malformed condition achieves is a rejected policy.
     *
     * @param type          {@code all}, {@code any}, {@code not}, {@code matches},
     *                      {@code containsAny}, {@code containsAll},
     *                      {@code attributeIn}, {@code lengthExceeds}, {@code always}
     * @param operands      sub-conditions, for the boolean combinators
     * @param target        which payload field to inspect
     * @param pattern       regular expression, for {@code matches}
     * @param terms         literal terms, for the {@code contains*} forms
     * @param attribute     request attribute name, for {@code attributeIn}
     * @param values        permitted attribute values
     * @param maxCharacters ceiling, for {@code lengthExceeds}
     */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record PublishedCondition(
            String type,
            List<PublishedCondition> operands,
            String target,
            String pattern,
            Set<String> terms,
            String attribute,
            Set<String> values,
            Integer maxCharacters) {
    }
}
