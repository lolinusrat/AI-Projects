package com.enterprise.ai.guardrail.orchestrator;

import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Severity;
import com.enterprise.ai.guardrail.common.policy.AggregationStrategy;
import com.enterprise.ai.guardrail.common.policy.CheckSetting;
import com.enterprise.ai.guardrail.common.policy.GuardrailProfile;
import com.enterprise.ai.guardrail.common.result.GuardrailEvaluation;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Turns many detectors' conclusions into one decision.
 *
 * <p>The single place in the service where a verdict is reached. Detectors propose,
 * policy weighs, and this class decides — which means the rules below are the
 * service's actual behaviour, and every one of them is a policy judgement written
 * down rather than an implementation detail.
 *
 * <h2>The order the rules are applied in</h2>
 *
 * <ol>
 *   <li><strong>Advisory results are stripped of authority.</strong> Already
 *       enforced by {@link CheckSetting#proposedDecision()}, and re-checked here,
 *       because an advisory detector acquiring the power to block is the failure
 *       that makes teams stop trusting the advisory rollout path entirely.
 *   <li><strong>Failures are converted under the profile's failure mode.</strong>
 *       A detector that did not run is not a detector that passed. Fail-closed
 *       profiles turn that into a block; fail-open ones into a warning. This
 *       happens <em>before</em> aggregation so that the failure competes on equal
 *       terms with real findings.
 *   <li><strong>The strategy runs</strong> — highest-severity or weighted.
 *   <li><strong>Redaction is validated.</strong> A decision to redact that cannot
 *       actually be carried out, or that would gut the response, escalates to a
 *       block. Reporting {@code REDACT} while returning the original text is the
 *       one outcome here that would actively mislead the caller.
 * </ol>
 */
public class DecisionAggregator {

    private static final Logger log = LoggerFactory.getLogger(DecisionAggregator.class);

    private final Redactor redactor;

    public DecisionAggregator(Redactor redactor) {
        this.redactor = redactor;
    }

    /** Aggregates {@code results} into the service's answer. */
    public GuardrailEvaluation aggregate(GuardrailExecutionContext context,
                                         List<GuardrailResult> results) {
        GuardrailProfile profile = context.profile();

        Decision decision = Decision.ALLOW;
        Severity severity = Severity.INFO;
        boolean degraded = false;

        for (GuardrailResult result : results) {
            if (result.failedToComplete()) {
                degraded = true;
                decision = Decision.escalate(decision, failureDecision(context, result));
                // A failure has no severity of its own — nothing was found — but a
                // fail-closed profile treating it as a block should not then report
                // INFO as the reason. HIGH reflects "we could not check", which is
                // what the operator needs to see.
                if (profile.failClosed()) {
                    severity = Severity.max(severity, Severity.HIGH);
                }
                continue;
            }
            if (!result.completed() || !result.hasEvidence()) {
                continue;
            }
            severity = Severity.max(severity, result.severity());
        }

        decision = Decision.escalate(decision, switch (profile.aggregation()) {
            case HIGHEST_SEVERITY -> highestSeverity(results);
            case WEIGHTED -> weighted(context, results);
        });

        String redactedText = null;
        if (decision == Decision.REDACT) {
            Redactor.Result redaction = redactor.redact(context, results);
            if (!redaction.changed()) {
                // Nothing to redact means the findings had no usable spans. Serving
                // the original text under a REDACT decision would tell the caller
                // the content was cleaned when it was not.
                log.warn("request {} decided REDACT but no redactable span was found; "
                        + "escalating to BLOCK", context.requestId());
                decision = Decision.BLOCK;
            } else if (redaction.isUnusable()) {
                log.info("request {} would have {}% of its text redacted; escalating to BLOCK",
                        context.requestId(), Math.round(redaction.fractionRemoved() * 100));
                decision = Decision.BLOCK;
            } else {
                redactedText = redaction.text();
            }
        }

        return new GuardrailEvaluation(
                context.requestId(),
                context.phase(),
                decision,
                severity,
                results,
                redactedText,
                context.coordinates(),
                Instant.now(),
                context.ledger().elapsed(),
                context.timings(),
                degraded);
    }

    /**
     * What a detector's failure proposes.
     *
     * <p>An advisory check that fails proposes nothing. It could not have changed
     * the outcome had it succeeded, so its failure must not either — otherwise a
     * detector deployed in advisory mode to measure its false-positive rate starts
     * blocking traffic the moment it is unhealthy, which is exactly the risk
     * advisory mode exists to avoid.
     */
    private Decision failureDecision(GuardrailExecutionContext context, GuardrailResult result) {
        CheckSetting setting = context.settingFor(result.check());
        if (setting.mode() == CheckSetting.EnforcementMode.ADVISORY) {
            return Decision.WARN;
        }
        return context.profile().failureDecision();
    }

    /** The most restrictive proposal wins. */
    private Decision highestSeverity(List<GuardrailResult> results) {
        Decision decision = Decision.ALLOW;
        for (GuardrailResult result : results) {
            if (result.completed() && result.hasEvidence()) {
                decision = Decision.escalate(decision, result.decision());
            }
        }
        return decision;
    }

    /**
     * Findings accumulate a score against the profile's threshold.
     *
     * <p>Two guards keep this from being worse than the simple strategy:
     *
     * <ul>
     *   <li>Confidence scales each contribution, so a detector that is 30% sure
     *       contributes 30% of its weight. Otherwise a low-confidence guess counts
     *       as much as a checksum-validated certainty.
     *   <li>A {@code CRITICAL} finding escalates on its own, outside the score
     *       entirely. Weighted aggregation exists so several weak signals can add
     *       up — never so that a confirmed private key can be outvoted by a pile of
     *       clean results.
     * </ul>
     */
    private Decision weighted(GuardrailExecutionContext context, List<GuardrailResult> results) {
        double score = 0.0d;
        Decision strongest = Decision.ALLOW;
        Decision criticalEscalation = Decision.ALLOW;

        for (GuardrailResult result : results) {
            if (!result.completed() || !result.hasEvidence()) {
                continue;
            }
            CheckSetting setting = context.settingFor(result.check());
            if (setting.mode() == CheckSetting.EnforcementMode.ADVISORY) {
                continue;
            }
            if (result.severity() == Severity.CRITICAL) {
                criticalEscalation = Decision.escalate(criticalEscalation, result.decision());
            }
            score += result.severity().weight() * setting.weight() * result.confidence();
            strongest = Decision.escalate(strongest, result.decision());
        }

        Decision fromScore = score >= context.profile().weightedThreshold()
                ? strongest
                : (score > 0.0d ? Decision.WARN : Decision.ALLOW);

        return Decision.escalate(fromScore, criticalEscalation);
    }
}
