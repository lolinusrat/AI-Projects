package com.enterprise.ai.control.common.spec;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.identity.ConfigurationRef;
import com.enterprise.ai.control.common.validation.ValidationResult;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * A registered consumer of the platform.
 *
 * <p>Two thirds of this record is not technical, and that is deliberate. An
 * application without a cost centre cannot be charged back, and one without a
 * reachable contact cannot be paged when its guardrails start firing — at which
 * point the platform team owns a problem it cannot fix and cannot escalate.
 * Requiring both at registration is far cheaper than chasing them during an
 * incident.
 *
 * <p>The three defaults are inheritance, not assignment. They become
 * application-scoped policy bindings in every snapshot, and a use case that sets
 * nothing gets them; a use case that overrides one still inherits the other two.
 *
 * @param name                  human-readable name
 * @param description           what the application does
 * @param owner                 accountable individual or team
 * @param businessUnit          organisational owner, for reporting
 * @param costCentre            where spend is charged
 * @param contacts              who to reach, by purpose
 * @param environments          environments this application is approved to run in
 * @param defaultModelProfile   profile its use cases inherit
 * @param defaultGuardrailPolicy guardrail policy its use cases inherit
 * @param defaultEvaluationPolicy evaluation policy its use cases inherit
 * @param defaultBudgetPolicy   budget its use cases inherit
 */
public record ApplicationSpec(
        String name,
        String description,
        String owner,
        String businessUnit,
        String costCentre,
        List<Contact> contacts,
        Set<String> environments,
        String defaultModelProfile,
        String defaultGuardrailPolicy,
        String defaultEvaluationPolicy,
        String defaultBudgetPolicy) implements ConfigurationSpec {

    public ApplicationSpec {
        contacts = contacts == null ? List.of() : List.copyOf(contacts);
        environments = environments == null ? Set.of() : Set.copyOf(environments);
    }

    @Override
    public ConfigurationKind kind() {
        return ConfigurationKind.APPLICATION;
    }

    @Override
    public Set<ConfigurationRef> references() {
        Set<ConfigurationRef> refs = new LinkedHashSet<>();
        addIfPresent(refs, ConfigurationKind.MODEL_PROFILE, defaultModelProfile);
        addIfPresent(refs, ConfigurationKind.GUARDRAIL_POLICY, defaultGuardrailPolicy);
        addIfPresent(refs, ConfigurationKind.EVALUATION_POLICY, defaultEvaluationPolicy);
        addIfPresent(refs, ConfigurationKind.BUDGET_POLICY, defaultBudgetPolicy);
        return refs;
    }

    static void addIfPresent(Set<ConfigurationRef> refs, ConfigurationKind kind, String objectId) {
        ConfigurationRef ref = ConfigurationRef.of(kind, objectId);
        if (ref != null) {
            refs.add(ref);
        }
    }

    @Override
    public void validate(ValidationResult result) {
        result.addIf(isBlank(name), "spec.name", "an application needs a name")
                .addIf(isBlank(owner), "spec.owner", "an application needs an accountable owner")
                .addIf(isBlank(businessUnit), "spec.businessUnit",
                        "an application needs a business unit for reporting")
                .addIf(isBlank(costCentre), "spec.costCentre",
                        "an application needs a cost centre; without one its spend cannot be charged back")
                .addIf(environments.isEmpty(), "spec.environments",
                        "an application needs at least one approved environment")
                .addIf(contacts.stream().noneMatch(contact -> contact.purpose() == ContactPurpose.INCIDENT),
                        "spec.contacts",
                        "an application needs at least one INCIDENT contact");

        for (int index = 0; index < contacts.size(); index++) {
            contacts.get(index).validate(result, "spec.contacts[" + index + "]");
        }
    }

    static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    /**
     * Someone to reach about this application.
     *
     * @param purpose why you would contact them
     * @param name    person or rota
     * @param email   address, or a group alias
     */
    public record Contact(ContactPurpose purpose, String name, String email) {

        void validate(ValidationResult result, String path) {
            result.addIf(purpose == null, path + ".purpose", "a contact needs a purpose")
                    .addIf(isBlank(name), path + ".name", "a contact needs a name")
                    .addIf(email == null || !email.contains("@"), path + ".email",
                            "a contact needs an email address");
        }
    }

    /** Why you would contact someone about an application. */
    public enum ContactPurpose {

        /** Paged when the application's traffic is failing. */
        INCIDENT,

        /** Consulted on prompt and policy changes. */
        TECHNICAL,

        /** Answers for spend and chargeback. */
        COMMERCIAL,

        /** Signs off on risk and data handling. */
        GOVERNANCE
    }
}
