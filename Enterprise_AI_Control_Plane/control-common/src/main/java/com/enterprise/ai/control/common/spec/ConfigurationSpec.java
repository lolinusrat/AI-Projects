package com.enterprise.ai.control.common.spec;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.identity.ConfigurationRef;
import com.enterprise.ai.control.common.validation.ValidationResult;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import java.util.Set;

/**
 * The governed payload of one configuration version.
 *
 * <p>Everything <em>around</em> a specification — who owns it, what version it
 * is, whether it has been approved, when it was published, who approved it — is
 * modelled once, in {@link com.enterprise.ai.control.common.domain.ConfigurationVersion}.
 * A specification is only the part that differs between registries. That split is
 * why there is one approval workflow rather than ten, and why adding a registry
 * does not add a lifecycle to maintain.
 *
 * <p>Sealed, so the compiler can prove that every switch over specification types
 * is exhaustive. The alternative — an open interface with a default branch —
 * turns "someone added a registry and forgot the assembler" from a compile error
 * into a snapshot that silently omits a policy.
 *
 * <h2>Serialization</h2>
 *
 * <p>Persisted as JSON in a single column, tagged with {@code kind}. The tag is
 * the enum constant, not a class name: a stored document must survive the class
 * being moved or renamed, and a Java package path baked into six years of audit
 * rows is a refactor nobody will ever be allowed to do.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, include = JsonTypeInfo.As.PROPERTY, property = "kind")
@JsonSubTypes({
        @JsonSubTypes.Type(value = ApplicationSpec.class, name = "APPLICATION"),
        @JsonSubTypes.Type(value = UseCaseSpec.class, name = "USE_CASE"),
        @JsonSubTypes.Type(value = PromptSpec.class, name = "PROMPT"),
        @JsonSubTypes.Type(value = ModelSpec.class, name = "MODEL"),
        @JsonSubTypes.Type(value = ModelProfileSpec.class, name = "MODEL_PROFILE"),
        @JsonSubTypes.Type(value = RoutingPolicySpec.class, name = "ROUTING_POLICY"),
        @JsonSubTypes.Type(value = GuardrailPolicySpec.class, name = "GUARDRAIL_POLICY"),
        @JsonSubTypes.Type(value = BudgetPolicySpec.class, name = "BUDGET_POLICY"),
        @JsonSubTypes.Type(value = EvaluationPolicySpec.class, name = "EVALUATION_POLICY"),
        @JsonSubTypes.Type(value = AgentSpec.class, name = "AGENT")
})
public sealed interface ConfigurationSpec
        permits ApplicationSpec, UseCaseSpec, PromptSpec, ModelSpec, ModelProfileSpec,
        RoutingPolicySpec, GuardrailPolicySpec, BudgetPolicySpec, EvaluationPolicySpec, AgentSpec {

    /**
     * Which registry this specification belongs to.
     *
     * <p>{@code @JsonIgnore} because the polymorphic {@code kind} property is
     * already written by the type resolver; letting the accessor be discovered
     * too would emit the field twice and fail to read back.
     */
    @JsonIgnore
    ConfigurationKind kind();

    /**
     * Everything this specification depends on, by identifier.
     *
     * <p>Drives referential-integrity checks at submission and cycle detection at
     * publication. Implementations must list every reference they carry — an
     * omitted edge is a dangling pointer that reaches a runtime snapshot.
     */
    @JsonIgnore
    default Set<ConfigurationRef> references() {
        return Set.of();
    }

    /**
     * Checks this specification against itself.
     *
     * <p>Scoped strictly to what can be decided without reading another object:
     * required fields, ranges, internal contradictions. Whether a referenced
     * policy exists is a question for the registry, not for a record that has
     * never seen one.
     */
    void validate(ValidationResult result);
}
