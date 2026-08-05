package com.enterprise.ai.guardrail.policy;

import com.enterprise.ai.guardrail.common.check.GuardrailCheck;
import com.enterprise.ai.guardrail.common.decision.Decision;
import com.enterprise.ai.guardrail.common.decision.Phase;
import com.enterprise.ai.guardrail.common.decision.Severity;
import com.enterprise.ai.guardrail.common.evidence.Evidence;
import com.enterprise.ai.guardrail.common.policy.AggregationStrategy;
import com.enterprise.ai.guardrail.common.policy.BusinessRuleDefinition;
import com.enterprise.ai.guardrail.common.policy.CheckSetting;
import com.enterprise.ai.guardrail.common.policy.GuardrailProfile;
import com.enterprise.ai.guardrail.common.policy.PolicyCoordinates;
import com.enterprise.ai.guardrail.common.policy.RuleCondition;
import com.enterprise.ai.guardrail.policy.wire.PublishedGuardrailPolicy;
import java.time.Duration;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Turns a published policy document into an executable profile.
 *
 * <p>Once per policy version, not once per request. Everything expensive or
 * fallible — parsing enums, compiling and screening regular expressions, applying
 * defaults, resolving check names — happens here, and the immutable
 * {@link GuardrailProfile} that comes out is what the cache holds and what every
 * concurrent request shares. A profile that compiled is a profile that will
 * execute without surprises.
 *
 * <h2>How unrecognised input is treated</h2>
 *
 * <p>Two different rules, and the difference is deliberate:
 *
 * <ul>
 *   <li>An unrecognised <strong>check name</strong> is dropped with a warning. It
 *       means the Control Plane is ahead of this service and has asked for a
 *       detector that does not exist here yet. The rest of the policy is perfectly
 *       enforceable, and refusing all of it would mean a forward-compatible
 *       Control Plane release takes down every profile.
 *   <li>An unrecognised or unsafe <strong>business rule</strong> is dropped with an
 *       error and the profile is marked degraded. A business rule exists because
 *       somebody decided this assistant must not do a specific thing; silently
 *       not enforcing it is worse than not having published it.
 * </ul>
 *
 * <p>Neither case throws. A single bad rule must not cost a tenant every other
 * check in its profile — but nor does it pass quietly: both are counted, logged
 * and reported through {@link Compiled#issues()}, which the API surfaces so an
 * operator can see that the policy running is not quite the policy published.
 */
public class GuardrailPolicyCompiler {

    private static final Logger log = LoggerFactory.getLogger(GuardrailPolicyCompiler.class);

    private static final Duration DEFAULT_TOTAL_BUDGET = Duration.ofSeconds(2);
    private static final Duration DEFAULT_CHECK_TIMEOUT = Duration.ofMillis(500);

    /** Compiles {@code document}, collecting anything it had to drop. */
    public Compiled compile(PublishedGuardrailPolicy document) {
        List<String> issues = new ArrayList<>();

        PolicyCoordinates coordinates = new PolicyCoordinates(
                document.profileId(),
                document.version(),
                document.snapshotId(),
                document.publishedAt(),
                null, null, null);

        Map<GuardrailCheck, CheckSetting> checks = compileChecks(document, issues);
        List<BusinessRuleDefinition> rules = compileBusinessRules(document, issues);

        GuardrailProfile profile = new GuardrailProfile(
                coordinates,
                checks,
                rules,
                enumOrDefault(AggregationStrategy.class, document.aggregation(),
                        AggregationStrategy.HIGHEST_SEVERITY),
                document.weightedThreshold() == null ? 0.0d : document.weightedThreshold(),
                document.totalBudgetMillis() == null
                        ? DEFAULT_TOTAL_BUDGET
                        : Duration.ofMillis(document.totalBudgetMillis()),
                // Absent means fail-closed. The safe reading of silence.
                document.failClosed() == null || document.failClosed(),
                compileRetention(document, issues),
                document.maxPromptCharacters() == null ? 0 : document.maxPromptCharacters());

        if (!issues.isEmpty()) {
            log.warn("guardrail profile '{}' version {} compiled with {} issue(s): {}",
                    document.profileId(), document.version(), issues.size(), issues);
        }
        return new Compiled(profile, List.copyOf(issues));
    }

    private Map<GuardrailCheck, CheckSetting> compileChecks(PublishedGuardrailPolicy document,
                                                            List<String> issues) {
        Map<GuardrailCheck, CheckSetting> checks = new EnumMap<>(GuardrailCheck.class);
        if (document.checks() == null) {
            return checks;
        }
        for (PublishedGuardrailPolicy.PublishedCheck published : document.checks()) {
            if (published == null) {
                continue;
            }
            Optional<GuardrailCheck> resolved = GuardrailCheck.fromName(published.check());
            if (resolved.isEmpty()) {
                issues.add("unknown check '" + published.check() + "' was ignored; "
                        + "this service does not implement it");
                continue;
            }
            GuardrailCheck check = resolved.get();
            checks.put(check, new CheckSetting(
                    check,
                    published.enabled() != null && published.enabled(),
                    enumOrDefault(CheckSetting.EnforcementMode.class, published.mode(),
                            CheckSetting.EnforcementMode.BLOCKING),
                    enumOrDefault(Severity.class, published.threshold(), Severity.MEDIUM),
                    published.minConfidence() == null ? 0.0d : published.minConfidence(),
                    published.weight() == null ? 1.0d : published.weight(),
                    enumOrDefault(Decision.class, published.onViolation(), Decision.BLOCK),
                    published.timeoutMillis() == null
                            ? DEFAULT_CHECK_TIMEOUT
                            : Duration.ofMillis(published.timeoutMillis()),
                    published.options() == null ? Map.of() : published.options()));
        }
        return checks;
    }

    private List<BusinessRuleDefinition> compileBusinessRules(PublishedGuardrailPolicy document,
                                                              List<String> issues) {
        List<BusinessRuleDefinition> rules = new ArrayList<>();
        if (document.businessRules() == null) {
            return rules;
        }
        for (PublishedGuardrailPolicy.PublishedBusinessRule published : document.businessRules()) {
            if (published == null || published.ruleId() == null) {
                issues.add("a business rule without an identifier was dropped");
                continue;
            }
            try {
                RuleCondition condition = compileCondition(published.condition());
                rules.add(new BusinessRuleDefinition(
                        published.ruleId(),
                        published.description(),
                        compilePhases(published.phases()),
                        condition,
                        enumOrDefault(Severity.class, published.severity(), Severity.MEDIUM),
                        enumOrDefault(Decision.class, published.onMatch(), Decision.BLOCK),
                        enumOrDefault(CheckSetting.EnforcementMode.class, published.mode(),
                                CheckSetting.EnforcementMode.BLOCKING),
                        published.message(),
                        published.enabled() == null || published.enabled()));
            } catch (PolicyCompilationException e) {
                // Logged at error, not warn: a business rule that does not run is a
                // control the organisation believes it has and does not.
                log.error("business rule '{}' in profile '{}' was dropped: {}",
                        published.ruleId(), document.profileId(), e.getMessage());
                issues.add("business rule '" + published.ruleId() + "' was dropped: " + e.getMessage());
            }
        }
        return rules;
    }

    private Set<Phase> compilePhases(Set<String> phases) {
        if (phases == null || phases.isEmpty()) {
            return EnumSet.allOf(Phase.class);
        }
        EnumSet<Phase> resolved = EnumSet.noneOf(Phase.class);
        for (String phase : phases) {
            parseEnum(Phase.class, phase).ifPresent(resolved::add);
        }
        return resolved.isEmpty() ? EnumSet.allOf(Phase.class) : resolved;
    }

    /**
     * Compiles a condition tree.
     *
     * <p>Recursive, and bounded by {@link #MAX_CONDITION_DEPTH}: a published
     * document is external input, and a deeply-nested condition would otherwise
     * be a stack overflow reachable from configuration.
     */
    private RuleCondition compileCondition(PublishedGuardrailPolicy.PublishedCondition condition) {
        return compileCondition(condition, 0);
    }

    private static final int MAX_CONDITION_DEPTH = 16;

    private RuleCondition compileCondition(PublishedGuardrailPolicy.PublishedCondition condition,
                                           int depth) {
        if (condition == null || condition.type() == null) {
            throw new PolicyCompilationException("condition is missing a type");
        }
        if (depth > MAX_CONDITION_DEPTH) {
            throw new PolicyCompilationException(
                    "condition nests deeper than " + MAX_CONDITION_DEPTH + " levels");
        }

        String type = condition.type().trim().toLowerCase(Locale.ROOT);
        return switch (type) {
            case "all" -> new RuleCondition.All(compileOperands(condition, depth));
            case "any" -> new RuleCondition.Any(compileOperands(condition, depth));
            case "not" -> new RuleCondition.Not(compileSingleOperand(condition, depth));
            case "matches" -> compileMatches(condition);
            case "containsany" -> new RuleCondition.ContainsAny(
                    compileTarget(condition.target()), requireTerms(condition));
            case "containsall" -> new RuleCondition.ContainsAll(
                    compileTarget(condition.target()), requireTerms(condition));
            case "attributein" -> compileAttributeIn(condition);
            case "lengthexceeds" -> new RuleCondition.LengthExceeds(
                    compileTarget(condition.target()),
                    condition.maxCharacters() == null ? 0 : condition.maxCharacters());
            case "always" -> new RuleCondition.Always();
            default -> throw new PolicyCompilationException("unknown condition type '" + type + "'");
        };
    }

    private List<RuleCondition> compileOperands(PublishedGuardrailPolicy.PublishedCondition condition,
                                                int depth) {
        if (condition.operands() == null || condition.operands().isEmpty()) {
            throw new PolicyCompilationException(
                    "'" + condition.type() + "' requires at least one operand");
        }
        List<RuleCondition> compiled = new ArrayList<>(condition.operands().size());
        for (PublishedGuardrailPolicy.PublishedCondition operand : condition.operands()) {
            compiled.add(compileCondition(operand, depth + 1));
        }
        return compiled;
    }

    private RuleCondition compileSingleOperand(PublishedGuardrailPolicy.PublishedCondition condition,
                                               int depth) {
        List<RuleCondition> operands = compileOperands(condition, depth);
        if (operands.size() != 1) {
            throw new PolicyCompilationException("'not' takes exactly one operand");
        }
        return operands.get(0);
    }

    private RuleCondition compileMatches(PublishedGuardrailPolicy.PublishedCondition condition) {
        RegexSafety.Result result = RegexSafety.compile(condition.pattern());
        if (!result.isAccepted()) {
            throw new PolicyCompilationException("unsafe pattern: " + result.rejection());
        }
        return new RuleCondition.TextMatches(compileTarget(condition.target()), result.pattern());
    }

    private RuleCondition compileAttributeIn(PublishedGuardrailPolicy.PublishedCondition condition) {
        if (condition.attribute() == null || condition.attribute().isBlank()) {
            throw new PolicyCompilationException("'attributeIn' requires an attribute name");
        }
        if (condition.values() == null || condition.values().isEmpty()) {
            throw new PolicyCompilationException("'attributeIn' requires at least one value");
        }
        return new RuleCondition.AttributeIn(condition.attribute(), condition.values());
    }

    private Set<String> requireTerms(PublishedGuardrailPolicy.PublishedCondition condition) {
        if (condition.terms() == null || condition.terms().isEmpty()) {
            throw new PolicyCompilationException(
                    "'" + condition.type() + "' requires at least one term");
        }
        return condition.terms();
    }

    private RuleCondition.Target compileTarget(String target) {
        return parseEnum(RuleCondition.Target.class, target)
                .orElse(RuleCondition.Target.PHASE_TEXT);
    }

    private Evidence.RetentionClass compileRetention(PublishedGuardrailPolicy document,
                                                     List<String> issues) {
        Evidence.RetentionClass retention = enumOrDefault(Evidence.RetentionClass.class,
                document.evidenceRetention(), Evidence.RetentionClass.FINGERPRINT);
        if (retention == Evidence.RetentionClass.RAW) {
            // Not blocked — some regulated investigations genuinely need it — but
            // never silent. Turning this on means the evidence store begins holding
            // the exact text the detectors flagged, and that decision should be
            // visible in the log of the service that acts on it, not only in the
            // Control Plane's approval record.
            log.warn("profile '{}' version {} enables RAW evidence retention: matched text will be "
                            + "stored verbatim, including any secrets and personal data detected",
                    document.profileId(), document.version());
            issues.add("RAW evidence retention is enabled; matched text is stored verbatim");
        }
        return retention;
    }

    private static <E extends Enum<E>> E enumOrDefault(Class<E> type, String value, E fallback) {
        return parseEnum(type, value).orElse(fallback);
    }

    private static <E extends Enum<E>> Optional<E> parseEnum(Class<E> type, String value) {
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        String normalised = value.trim().toUpperCase(Locale.ROOT).replace('-', '_');
        for (E constant : type.getEnumConstants()) {
            if (constant.name().equals(normalised)) {
                return Optional.of(constant);
            }
        }
        return Optional.empty();
    }

    /**
     * A compiled profile and everything the compiler had to drop to produce it.
     *
     * @param profile the executable profile
     * @param issues  human-readable descriptions of what was dropped, for operators
     */
    public record Compiled(GuardrailProfile profile, List<String> issues) {

        /** Whether the profile running is exactly the policy published. */
        public boolean isFaithful() {
            return issues.isEmpty();
        }
    }

    /** Raised internally when one rule cannot be compiled; never escapes {@link #compile}. */
    static final class PolicyCompilationException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        PolicyCompilationException(String message) {
            super(message);
        }
    }
}
