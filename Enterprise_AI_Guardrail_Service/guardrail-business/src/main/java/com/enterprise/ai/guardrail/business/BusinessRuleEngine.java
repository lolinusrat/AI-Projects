package com.enterprise.ai.guardrail.business;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Phase;
import com.enterprise.ai.guardrail.common.decision.Severity;
import com.enterprise.ai.guardrail.common.evidence.Evidence;
import com.enterprise.ai.guardrail.common.evidence.TextSpan;
import com.enterprise.ai.guardrail.common.policy.BusinessRuleDefinition;
import com.enterprise.ai.guardrail.common.policy.CheckSetting;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import com.enterprise.ai.guardrail.common.spi.GuardrailRule;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Evaluates the enterprise business rules the Control Plane published.
 *
 * <h2>One detector, many rules</h2>
 *
 * <p>Every other check in this service is a detector with a fixed behaviour that a
 * policy switches on or off. This one is a small interpreter: the rules themselves
 * arrive as configuration, differ per profile, and change on a business cadence
 * rather than a release cadence. That is the whole reason it exists — "we must not
 * discuss the unannounced product" is a decision a product manager makes on a
 * Tuesday, and routing it through a code change and a deployment means it is
 * enforced a fortnight after it mattered.
 *
 * <p>It presents as a single {@link GuardrailRule} answering
 * {@link GuardrailCheck#BUSINESS_RULE}, so the pipeline treats it exactly like any
 * detector, with one budget and one result. Individual rules are distinguished
 * inside that result by {@link Evidence#ruleId()}, which is what an operator filters
 * on when asking how often rule {@code cx-004} fires.
 *
 * <h2>A failing rule does not take the others down</h2>
 *
 * <p>Each rule is evaluated independently and a failure is confined to that rule.
 * The alternative — one bad regex failing the whole business-rule check — would
 * mean a single mistyped rule silently disabling every business control on a
 * profile, which is precisely the outcome the organisation would least tolerate.
 * Failures are counted and surfaced, and if <em>every</em> rule fails the result is
 * reported as failed so the profile's failure mode applies.
 */
public class BusinessRuleEngine implements GuardrailRule {

    private static final Logger log = LoggerFactory.getLogger(BusinessRuleEngine.class);

    private static final String ID = "business-rules";

    private final ConditionEvaluator evaluator;

    public BusinessRuleEngine(ConditionEvaluator evaluator) {
        this.evaluator = evaluator;
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public GuardrailCheck check() {
        return GuardrailCheck.BUSINESS_RULE;
    }

    @Override
    public boolean supports(Phase phase) {
        return true;
    }

    @Override
    public int order() {
        // After the safety detectors. Business rules encode organisational
        // preference; a leaked credential outranks a competitor mention, and
        // running the cheap safety checks first lets the pipeline short-circuit
        // on one before spending time on the other.
        return 50;
    }

    @Override
    public String description() {
        return "Evaluates the enterprise business rules published for this profile. The rules "
                + "themselves are configuration; this is the interpreter.";
    }

    @Override
    public GuardrailResult execute(GuardrailExecutionContext context) {
        long started = System.nanoTime();
        List<BusinessRuleDefinition> rules = context.profile().businessRulesFor(context.phase());

        if (rules.isEmpty()) {
            return GuardrailResult.skipped(ID, check(),
                    "the profile publishes no business rules for this phase");
        }

        List<Evidence> evidence = new ArrayList<>();
        Severity worst = Severity.INFO;
        Decision proposed = Decision.ALLOW;
        int failures = 0;

        for (BusinessRuleDefinition rule : rules) {
            try {
                ConditionEvaluator.Match match = evaluator.evaluate(rule.condition(), context);
                if (!match.matched()) {
                    continue;
                }
                evidence.addAll(toEvidence(rule, match, context));
                worst = Severity.max(worst, rule.severity());
                proposed = Decision.escalate(proposed, rule.proposedDecision());
            } catch (RuntimeException e) {
                failures++;
                log.error("business rule '{}' in profile '{}' failed to evaluate: {}",
                        rule.ruleId(), context.guardrailProfileId(), e.toString());
            }
        }

        Duration elapsed = Duration.ofNanos(System.nanoTime() - started);

        // Every rule failing is not "nothing matched"; it is "nothing was checked",
        // and the two must not produce the same result.
        if (failures == rules.size()) {
            return GuardrailResult.failed(ID, check(), elapsed,
                    "every business rule failed to evaluate");
        }
        if (evidence.isEmpty()) {
            return GuardrailResult.clean(ID, check(), elapsed);
        }

        CheckSetting setting = context.settingFor(check());
        double confidence = 1.0d;
        return GuardrailResult.builder(ID, check())
                .evidence(evidence)
                .severity(worst)
                // Business rules are deterministic: the condition held or it did
                // not. Reporting anything below certainty would let a confidence
                // threshold silently discard a rule the organisation authored.
                .confidence(confidence)
                .decision(setting.isViolation(worst, confidence)
                        ? Decision.escalate(proposed, Decision.WARN)
                        : Decision.WARN)
                .message("the request violates an enterprise business rule")
                .duration(elapsed)
                .build();
    }

    private List<Evidence> toEvidence(BusinessRuleDefinition rule, ConditionEvaluator.Match match,
                                      GuardrailExecutionContext context) {
        List<Evidence> evidence = new ArrayList<>();
        if (match.spans().isEmpty()) {
            evidence.add(Evidence.builder(ID, check())
                    .ruleId(rule.ruleId())
                    .severity(rule.severity())
                    .confidence(1.0d)
                    .reason(rule.message())
                    .retention(context.profile().evidenceRetention())
                    .build());
            return evidence;
        }
        for (TextSpan span : match.spans().stream().limit(10).toList()) {
            evidence.add(Evidence.builder(ID, check())
                    .ruleId(rule.ruleId())
                    .severity(rule.severity())
                    .confidence(1.0d)
                    .span(span)
                    .reason(rule.message())
                    .retention(context.profile().evidenceRetention())
                    .build());
        }
        return evidence;
    }
}
