package com.enterprise.ai.guardrail.common.policy;

import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Phase;
import com.enterprise.ai.guardrail.common.decision.Severity;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * One enterprise business rule, as published by the Control Plane.
 *
 * <p>Business rules are where the organisation's own judgement lives — that this
 * assistant must not give financial advice, must not discuss a competitor's
 * pricing, must not acknowledge an unannounced product. None of that is a safety
 * property any general detector could infer, and all of it changes on a business
 * cadence rather than a release cadence, which is exactly why it is published
 * configuration rather than code.
 *
 * @param ruleId      stable identifier, carried into every piece of evidence
 * @param description what this rule is for, in language fit for an audit report
 * @param phases      which phases it applies to
 * @param condition   when it fires
 * @param severity    how serious a match is
 * @param onMatch     what a match proposes
 * @param mode        whether a match can change the decision
 * @param message     what to tell the caller; must not restate the offending text
 * @param enabled     whether the rule runs
 */
public record BusinessRuleDefinition(
        String ruleId,
        String description,
        Set<Phase> phases,
        RuleCondition condition,
        Severity severity,
        Decision onMatch,
        CheckSetting.EnforcementMode mode,
        String message,
        boolean enabled) {

    public BusinessRuleDefinition {
        Objects.requireNonNull(ruleId, "ruleId");
        Objects.requireNonNull(condition, "condition");
        phases = phases == null || phases.isEmpty()
                ? EnumSet.allOf(Phase.class)
                : java.util.Collections.unmodifiableSet(EnumSet.copyOf(phases));
        severity = severity == null ? Severity.MEDIUM : severity;
        onMatch = onMatch == null ? Decision.BLOCK : onMatch;
        mode = mode == null ? CheckSetting.EnforcementMode.BLOCKING : mode;
        message = message == null ? "the request violates business rule " + ruleId : message;
    }

    public boolean appliesTo(Phase phase) {
        return enabled && phases.contains(phase);
    }

    /** What a match proposes, with the advisory clamp applied. */
    public Decision proposedDecision() {
        return mode == CheckSetting.EnforcementMode.BLOCKING ? onMatch : Decision.WARN;
    }
}
