package com.enterprise.ai.guardrail.business;

import com.enterprise.ai.guardrail.common.context.EvaluationPayload;
import com.enterprise.ai.guardrail.common.context.GuardrailExecutionContext;
import com.enterprise.ai.guardrail.common.evidence.TextSpan;
import com.enterprise.ai.guardrail.common.policy.RuleCondition;
import com.enterprise.ai.guardrail.common.text.BoundedCharSequence;
import com.enterprise.ai.guardrail.common.text.NormalizedText;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Evaluates a compiled {@link RuleCondition} against a request.
 *
 * <p>A structural recursion over the sealed condition algebra. Because the algebra
 * is sealed, the {@code switch} below is exhaustive and the compiler enforces that
 * adding a condition type without handling it here does not build — which is the
 * property that makes a closed algebra worth the inconvenience over an expression
 * language.
 *
 * <p>Stateless and thread-safe; one instance serves every request.
 *
 * <h2>Matching produces spans, not just booleans</h2>
 *
 * <p>{@link #evaluate} answers whether a rule fired and <em>where</em>. A business
 * rule whose action is {@code REDACT} needs the location, and a reviewer looking
 * at "rule cx-004 fired" needs to know which part of a 4,000-word response caused
 * it. Returning a bare boolean would make both impossible, and would push every
 * caller into re-running the match to find out.
 */
public class ConditionEvaluator {

    /** Whether {@code condition} holds, and the spans that made it hold. */
    public Match evaluate(RuleCondition condition, GuardrailExecutionContext context) {
        return switch (condition) {
            case RuleCondition.All all -> evaluateAll(all, context);
            case RuleCondition.Any any -> evaluateAny(any, context);
            // Deliberately discards the operand's spans. A negation holds because
            // something was *absent*, and there is no location for an absence —
            // reporting the operand's spans would point a redactor at text that is
            // the reason the rule did not fire.
            case RuleCondition.Not not -> Match.of(!evaluate(not.operand(), context).matched());
            case RuleCondition.TextMatches matches -> evaluateMatches(matches, context);
            case RuleCondition.ContainsAny containsAny -> evaluateContainsAny(containsAny, context);
            case RuleCondition.ContainsAll containsAll -> evaluateContainsAll(containsAll, context);
            case RuleCondition.AttributeIn attributeIn -> evaluateAttributeIn(attributeIn, context);
            case RuleCondition.LengthExceeds lengthExceeds ->
                    evaluateLengthExceeds(lengthExceeds, context);
            case RuleCondition.Always ignored -> Match.of(true);
        };
    }

    /**
     * Conjunction, short-circuiting on the first false operand.
     *
     * <p>Short-circuiting matters beyond speed: rule authors put the cheap,
     * selective test first — an attribute check that excludes 99% of traffic —
     * precisely so the expensive regex behind it rarely runs. Evaluating both
     * regardless would silently discard that.
     */
    private Match evaluateAll(RuleCondition.All all, GuardrailExecutionContext context) {
        List<TextSpan> spans = new ArrayList<>();
        for (RuleCondition operand : all.operands()) {
            Match match = evaluate(operand, context);
            if (!match.matched()) {
                return Match.none();
            }
            spans.addAll(match.spans());
        }
        return new Match(true, List.copyOf(spans));
    }

    private Match evaluateAny(RuleCondition.Any any, GuardrailExecutionContext context) {
        List<TextSpan> spans = new ArrayList<>();
        boolean matched = false;
        for (RuleCondition operand : any.operands()) {
            Match match = evaluate(operand, context);
            if (match.matched()) {
                matched = true;
                spans.addAll(match.spans());
            }
        }
        return new Match(matched, List.copyOf(spans));
    }

    private Match evaluateMatches(RuleCondition.TextMatches condition,
                                  GuardrailExecutionContext context) {
        List<TextSpan> spans = new ArrayList<>();
        boolean matched = false;

        for (Target target : targetsOf(condition.target(), context)) {
            NormalizedText text = NormalizedText.of(target.text());
            try {
                java.util.regex.Matcher matcher =
                        BoundedCharSequence.matcher(condition.pattern(), text.normalized());
                int found = 0;
                while (matcher.find() && found < 10) {
                    found++;
                    matched = true;
                    spans.add(text.toOriginalSpan(target.field(), matcher.start(), matcher.end()));
                }
            } catch (BoundedCharSequence.BudgetExceededException e) {
                // The pattern ran away on this input despite the publication-time
                // screen. Propagated so the rule executor records the rule as
                // failed — the profile's failure mode then decides what that costs,
                // which is the right place for that decision. Treating it as "did
                // not match" would turn a resource attack into a silent bypass of
                // exactly the rule being attacked.
                throw new BusinessRuleEvaluationException(
                        "pattern exceeded its work budget on this input", e);
            }
        }
        return new Match(matched, List.copyOf(spans));
    }

    private Match evaluateContainsAny(RuleCondition.ContainsAny condition,
                                      GuardrailExecutionContext context) {
        List<TextSpan> spans = new ArrayList<>();
        for (Target target : targetsOf(condition.target(), context)) {
            NormalizedText text = NormalizedText.of(target.text());
            for (String term : condition.terms()) {
                spans.addAll(occurrences(text, target.field(), term));
            }
        }
        return new Match(!spans.isEmpty(), List.copyOf(spans));
    }

    /**
     * Conjunction over terms, across all targets collectively.
     *
     * <p>"Collectively" is the judgement call: a rule requiring both "pricing" and
     * "competitor" is satisfied when one appears in the user's question and the
     * other in the response. That is almost always what the author meant — the two
     * halves of a conversation are one exchange — and requiring both in a single
     * field would make the rule miss the case it was written for.
     */
    private Match evaluateContainsAll(RuleCondition.ContainsAll condition,
                                      GuardrailExecutionContext context) {
        List<Target> targets = targetsOf(condition.target(), context);
        List<TextSpan> spans = new ArrayList<>();

        for (String term : condition.terms()) {
            List<TextSpan> forTerm = new ArrayList<>();
            for (Target target : targets) {
                forTerm.addAll(occurrences(NormalizedText.of(target.text()), target.field(), term));
            }
            if (forTerm.isEmpty()) {
                return Match.none();
            }
            spans.addAll(forTerm);
        }
        return new Match(!condition.terms().isEmpty(), List.copyOf(spans));
    }

    private Match evaluateAttributeIn(RuleCondition.AttributeIn condition,
                                      GuardrailExecutionContext context) {
        Optional<String> value = resolveAttribute(condition.attribute(), context);
        return Match.of(value
                .map(resolved -> condition.values().stream().anyMatch(resolved::equalsIgnoreCase))
                .orElse(false));
    }

    private Match evaluateLengthExceeds(RuleCondition.LengthExceeds condition,
                                        GuardrailExecutionContext context) {
        int total = targetsOf(condition.target(), context).stream()
                .mapToInt(target -> target.text().length())
                .sum();
        return Match.of(total > condition.maxCharacters());
    }

    /**
     * Resolves a named request attribute.
     *
     * <p>The well-known identity fields are resolved first so that a rule can say
     * {@code tenant} without knowing the wire key the Runtime Service used;
     * anything else falls through to the raw attribute map, which is what makes a
     * rule against a bespoke attribution dimension possible without a release here.
     */
    private Optional<String> resolveAttribute(String name, GuardrailExecutionContext context) {
        return switch (name.toLowerCase(Locale.ROOT)) {
            case "tenant", "tenantid" -> Optional.ofNullable(context.tenant());
            case "application", "applicationid" -> Optional.ofNullable(context.application());
            case "usecase", "usecaseid" -> Optional.ofNullable(context.useCase());
            case "user", "userid" -> Optional.ofNullable(context.user());
            case "phase" -> Optional.of(context.phase().name());
            case "profile", "guardrailprofile" -> Optional.ofNullable(context.guardrailProfileId());
            default -> context.identity().attribute(name);
        };
    }

    private List<TextSpan> occurrences(NormalizedText text, String field, String term) {
        List<TextSpan> spans = new ArrayList<>();
        String haystack = text.normalized();
        int from = 0;
        while (spans.size() < 10) {
            int index = haystack.indexOf(term, from);
            if (index < 0) {
                break;
            }
            spans.add(text.toOriginalSpan(field, index, index + term.length()));
            from = index + Math.max(1, term.length());
        }
        return spans;
    }

    /** Resolves a target to the concrete fields it names in this phase. */
    private List<Target> targetsOf(RuleCondition.Target target, GuardrailExecutionContext context) {
        List<Target> targets = new ArrayList<>();
        switch (target) {
            case USER_TEXT -> addIfPresent(targets, EvaluationPayload.FIELD_USER, context.userText());
            case SYSTEM_TEXT -> addIfPresent(targets, EvaluationPayload.FIELD_SYSTEM,
                    context.systemText());
            case OUTPUT_TEXT -> addIfPresent(targets, EvaluationPayload.FIELD_OUTPUT,
                    context.outputText());
            case CONTEXT_TEXT -> {
                List<String> documents = context.contextTexts();
                for (int index = 0; index < documents.size(); index++) {
                    addIfPresent(targets, EvaluationPayload.contextField(index), documents.get(index));
                }
            }
            case PHASE_TEXT -> addIfPresent(targets, context.primaryField(), context.primaryText());
        }
        return targets;
    }

    private void addIfPresent(List<Target> targets, String field, String text) {
        if (text != null && !text.isEmpty()) {
            targets.add(new Target(field, text));
        }
    }

    private record Target(String field, String text) {
    }

    /** Whether a condition held, and where. */
    public record Match(boolean matched, List<TextSpan> spans) {

        public Match {
            spans = spans == null ? List.of() : List.copyOf(spans);
        }

        static Match of(boolean matched) {
            return new Match(matched, List.of());
        }

        static Match none() {
            return new Match(false, List.of());
        }
    }

    /** Raised when a condition cannot be evaluated; handled by the rule executor. */
    public static class BusinessRuleEvaluationException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        public BusinessRuleEvaluationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}
