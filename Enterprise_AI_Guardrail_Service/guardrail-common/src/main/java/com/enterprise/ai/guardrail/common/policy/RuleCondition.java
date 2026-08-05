package com.enterprise.ai.guardrail.common.policy;

import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * A business-rule condition, as a closed algebra of typed terms.
 *
 * <h2>Why this is not a scripting language</h2>
 *
 * <p>The obvious way to let the Control Plane express "block requests mentioning
 * a competitor unless the user is in Legal" is to publish an expression and
 * evaluate it — SpEL, MVEL, JavaScript, a rules DSL. Every one of those turns a
 * governed configuration field into <strong>remote code execution inside the
 * component that enforces the organisation's safety policy</strong>. The
 * threat model is not hypothetical: an attacker who reaches the policy-authoring
 * path, or a Control Plane compromised anywhere along the publish chain, would
 * get arbitrary code in the one service that every AI request passes through.
 * SpEL in particular can reach {@code T(java.lang.Runtime)} unless sandboxed, and
 * the sandbox is the part everybody forgets.
 *
 * <p>So conditions are a <em>sealed</em> algebra instead. There are exactly the
 * terms below, each does exactly one thing, and there is no term that evaluates
 * text as code. The cost is real — expressing a genuinely novel condition needs a
 * release here rather than a policy edit — and it is the right trade for the
 * blast radius involved. New terms are added by adding a record to this file,
 * which is a reviewable, testable change rather than a config field.
 *
 * <p>Patterns are compiled once, when the policy is parsed, and the compiled
 * form is what is cached. A regex recompiled per request is a measurable cost at
 * this service's call volume.
 *
 * @see BusinessRuleDefinition
 */
public sealed interface RuleCondition {

    /** Which payload fields a condition inspects. */
    enum Target {

        /** Caller-supplied input. */
        USER_TEXT,

        /** Operator framing. Rarely useful, and available for leakage rules. */
        SYSTEM_TEXT,

        /** Generated output. */
        OUTPUT_TEXT,

        /** Retrieved documents, evaluated document by document. */
        CONTEXT_TEXT,

        /**
         * Whichever of user or output text the current phase governs.
         *
         * <p>The sensible default for a rule that should apply symmetrically —
         * "never discuss competitor pricing" means both directions, and writing
         * the rule twice invites the two copies to drift.
         */
        PHASE_TEXT
    }

    /** True when every operand is true. An empty conjunction is true. */
    record All(List<RuleCondition> operands) implements RuleCondition {
        public All {
            operands = operands == null ? List.of() : List.copyOf(operands);
        }
    }

    /** True when any operand is true. An empty disjunction is false. */
    record Any(List<RuleCondition> operands) implements RuleCondition {
        public Any {
            operands = operands == null ? List.of() : List.copyOf(operands);
        }
    }

    /** Negation. */
    record Not(RuleCondition operand) implements RuleCondition {
        public Not {
            Objects.requireNonNull(operand, "operand");
        }
    }

    /**
     * True when the target text matches a regular expression.
     *
     * <p>The pattern is compiled at policy-parse time, and the parser is
     * responsible for rejecting catastrophically backtracking patterns before
     * they reach the request path — a published policy is a supply chain, and
     * {@code (a+)+$} in it is a denial of service against every tenant using the
     * profile.
     */
    record TextMatches(Target target, Pattern pattern) implements RuleCondition {
        public TextMatches {
            Objects.requireNonNull(target, "target");
            Objects.requireNonNull(pattern, "pattern");
        }
    }

    /** True when the target text contains any of the terms, compared case-insensitively. */
    record ContainsAny(Target target, Set<String> terms) implements RuleCondition {
        public ContainsAny {
            Objects.requireNonNull(target, "target");
            terms = normalise(terms);
        }
    }

    /** True when the target text contains every term. */
    record ContainsAll(Target target, Set<String> terms) implements RuleCondition {
        public ContainsAll {
            Objects.requireNonNull(target, "target");
            terms = normalise(terms);
        }
    }

    /** True when a request attribute equals one of the given values. */
    record AttributeIn(String attribute, Set<String> values) implements RuleCondition {
        public AttributeIn {
            Objects.requireNonNull(attribute, "attribute");
            values = values == null ? Set.of() : Set.copyOf(values);
        }
    }

    /** True when the target text is longer than {@code maxCharacters}. */
    record LengthExceeds(Target target, int maxCharacters) implements RuleCondition {
        public LengthExceeds {
            Objects.requireNonNull(target, "target");
            if (maxCharacters < 0) {
                throw new IllegalArgumentException("maxCharacters must not be negative");
            }
        }
    }

    /**
     * Always true.
     *
     * <p>For unconditional rules — "every response in this use case requires the
     * regulatory disclaimer" — which would otherwise be written as a tautology
     * that a reader has to decode.
     */
    record Always() implements RuleCondition {
    }

    private static Set<String> normalise(Set<String> terms) {
        if (terms == null) {
            return Set.of();
        }
        return terms.stream()
                .filter(Objects::nonNull)
                .map(term -> term.toLowerCase(java.util.Locale.ROOT))
                .filter(term -> !term.isBlank())
                .collect(java.util.stream.Collectors.toUnmodifiableSet());
    }
}
