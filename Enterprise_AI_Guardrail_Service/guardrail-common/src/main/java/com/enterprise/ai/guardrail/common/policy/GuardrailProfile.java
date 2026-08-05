package com.enterprise.ai.guardrail.common.policy;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Phase;
import com.enterprise.ai.guardrail.common.decision.Severity;
import com.enterprise.ai.guardrail.common.evidence.Evidence;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * A resolved, compiled guardrail profile: everything needed to execute one request.
 *
 * <p>This is the output of policy resolution, not its input. The Control Plane
 * publishes a document; {@code guardrail-policy} parses, validates and compiles
 * it — regexes compiled, unknown checks resolved, defaults applied — and the
 * result is this. Compiling once per policy version rather than once per request
 * is the difference between a profile lookup and a parse on the hot path.
 *
 * <p>Deeply immutable, and safely publishable across threads. The same instance
 * serves every concurrent request on a profile version, so any mutability here
 * would be a data race in the highest-traffic object in the service.
 *
 * @param coordinates       exactly which published policy this is
 * @param checks            per-check configuration, for every check this profile names
 * @param businessRules     enterprise rules, already compiled
 * @param aggregation       how several detectors' conclusions combine
 * @param weightedThreshold the score at which {@link AggregationStrategy#WEIGHTED} acts
 * @param totalBudget       the whole request's guardrail time budget
 * @param failClosed        what an internal failure means
 * @param evidenceRetention how much of a match evidence may carry
 * @param maxPromptCharacters size ceiling for the input phase; zero means unlimited
 */
public record GuardrailProfile(
        PolicyCoordinates coordinates,
        Map<GuardrailCheck, CheckSetting> checks,
        List<BusinessRuleDefinition> businessRules,
        AggregationStrategy aggregation,
        double weightedThreshold,
        Duration totalBudget,
        boolean failClosed,
        Evidence.RetentionClass evidenceRetention,
        int maxPromptCharacters) {

    public GuardrailProfile {
        Objects.requireNonNull(coordinates, "coordinates");
        checks = checks == null || checks.isEmpty()
                ? Map.of()
                : java.util.Collections.unmodifiableMap(new EnumMap<>(checks));
        businessRules = businessRules == null ? List.of() : List.copyOf(businessRules);
        aggregation = aggregation == null ? AggregationStrategy.HIGHEST_SEVERITY : aggregation;
        totalBudget = totalBudget == null ? Duration.ofSeconds(2) : totalBudget;
        evidenceRetention = evidenceRetention == null
                ? Evidence.RetentionClass.FINGERPRINT
                : evidenceRetention;
        weightedThreshold = weightedThreshold <= 0.0d ? Severity.HIGH.weight() : weightedThreshold;
        maxPromptCharacters = Math.max(0, maxPromptCharacters);
    }

    /**
     * The setting for a check, defaulting to disabled.
     *
     * <p>Default-deny, and worth being explicit about: a check the profile did not
     * name does not run. The alternative — running everything unless switched off
     * — sounds safer and is worse, because it means a detector shipped next month
     * silently starts blocking traffic for every existing profile, with nobody
     * having approved it. Turning a check on is a governed act.
     */
    public CheckSetting settingFor(GuardrailCheck check) {
        CheckSetting setting = checks.get(check);
        return setting == null ? CheckSetting.disabled(check) : setting;
    }

    public boolean isEnabled(GuardrailCheck check) {
        return settingFor(check).enabled();
    }

    /** The checks this profile runs in {@code phase}, in a stable order. */
    public List<GuardrailCheck> enabledChecks(Phase phase) {
        List<GuardrailCheck> enabled = new ArrayList<>();
        for (GuardrailCheck check : GuardrailCheck.values()) {
            if (check.appliesTo(phase) && isEnabled(check)) {
                enabled.add(check);
            }
        }
        return List.copyOf(enabled);
    }

    /** Whether this profile has anything to do in {@code phase}. */
    public boolean hasWorkFor(Phase phase) {
        return !enabledChecks(phase).isEmpty()
                || businessRules.stream().anyMatch(rule -> rule.appliesTo(phase));
    }

    /** The business rules that apply in {@code phase}. */
    public List<BusinessRuleDefinition> businessRulesFor(Phase phase) {
        return businessRules.stream().filter(rule -> rule.appliesTo(phase)).toList();
    }

    /**
     * What an internal failure — a detector that threw, a budget exhausted —
     * should propose.
     *
     * <p>Fail-closed by default. A control that stops being enforced the moment it
     * is unhealthy is not a control: an outage becomes the cheapest way around it,
     * and the audit trail shows an unbroken run of allowed requests. Fail-open
     * exists because some low-risk use cases genuinely prefer availability, but it
     * is an explicit per-profile decision made in the Control Plane, not something
     * this service falls back to under load.
     */
    public Decision failureDecision() {
        return failClosed ? Decision.BLOCK : Decision.WARN;
    }

    /**
     * A profile that evaluates nothing.
     *
     * <p>Returned for a phase the policy has no checks for, so that the
     * orchestrator has a real profile to record coordinates from rather than a
     * null it has to branch on.
     */
    public static GuardrailProfile empty(PolicyCoordinates coordinates) {
        return new GuardrailProfile(coordinates, Map.of(), List.of(),
                AggregationStrategy.HIGHEST_SEVERITY, 0.0d, Duration.ofSeconds(2),
                true, Evidence.RetentionClass.FINGERPRINT, 0);
    }
}
