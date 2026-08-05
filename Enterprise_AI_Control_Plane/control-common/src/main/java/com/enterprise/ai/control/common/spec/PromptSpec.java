package com.enterprise.ai.control.common.spec;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.identity.ConfigurationRef;
import com.enterprise.ai.control.common.validation.ValidationResult;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * An operator-authored prompt template and the variables that fill it.
 *
 * <p>The interesting work here is {@link #validate}, which parses the templates
 * and cross-checks them against the declared variables in both directions. A
 * placeholder with no declaration renders as literal {@code {{customerName}}}
 * text inside a production prompt — the model sees the braces, produces
 * something plausible, and nothing anywhere reports an error. A declaration with
 * no placeholder is the reverse: callers are made to supply a value that is
 * never used, usually because the template was edited and the variable list was
 * not.
 *
 * <p>Catching both at submission is the entire argument for a prompt registry
 * over a string in a properties file.
 *
 * @param name                    human-readable name
 * @param description             what the prompt is for
 * @param systemTemplate          operator-authored framing
 * @param userTemplate            optional user-turn template
 * @param variables               declared variables
 * @param modelProfile            profile this prompt is authored against
 * @param allowCallerSystemPrompt whether a caller may add system framing of its own
 * @param maxContextTokens        ceiling on the composed prompt
 * @param tags                    free-form labels for search and reporting
 */
public record PromptSpec(
        String name,
        String description,
        String systemTemplate,
        String userTemplate,
        List<Variable> variables,
        String modelProfile,
        boolean allowCallerSystemPrompt,
        Integer maxContextTokens,
        Set<String> tags) implements ConfigurationSpec {

    /**
     * Exactly the pattern the Runtime Service's template renderer uses.
     *
     * <p>Duplicated rather than shared, because the alternative is a compile-time
     * dependency from the management plane onto the execution plane, which would
     * invert the direction the whole platform depends in. The duplication is
     * pinned by a contract test; if the runtime's syntax ever changes, that test
     * is where it is meant to be noticed.
     */
    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{\\s*([a-zA-Z0-9_.-]+)\\s*}}");

    public PromptSpec {
        variables = variables == null ? List.of() : List.copyOf(variables);
        tags = tags == null ? Set.of() : Set.copyOf(tags);
    }

    @Override
    public ConfigurationKind kind() {
        return ConfigurationKind.PROMPT;
    }

    @Override
    public Set<ConfigurationRef> references() {
        Set<ConfigurationRef> refs = new LinkedHashSet<>();
        ApplicationSpec.addIfPresent(refs, ConfigurationKind.MODEL_PROFILE, modelProfile);
        return refs;
    }

    /** Every placeholder appearing in either template, in a stable order. */
    public Set<String> placeholders() {
        Set<String> found = new TreeSet<>();
        collectPlaceholders(systemTemplate, found);
        collectPlaceholders(userTemplate, found);
        return found;
    }

    private static void collectPlaceholders(String template, Set<String> into) {
        if (template == null) {
            return;
        }
        Matcher matcher = PLACEHOLDER.matcher(template);
        while (matcher.find()) {
            into.add(matcher.group(1));
        }
    }

    /** Variables a caller must supply, i.e. required ones with no default. */
    public Set<String> requiredVariableNames() {
        return variables.stream()
                .filter(Variable::required)
                .map(Variable::name)
                .collect(Collectors.toCollection(TreeSet::new));
    }

    @Override
    public void validate(ValidationResult result) {
        result.addIf(ApplicationSpec.isBlank(name), "spec.name", "a prompt needs a name")
                .addIf(ApplicationSpec.isBlank(systemTemplate) && ApplicationSpec.isBlank(userTemplate),
                        "spec.systemTemplate",
                        "a prompt needs at least one of systemTemplate or userTemplate")
                .addIf(maxContextTokens != null && maxContextTokens <= 0, "spec.maxContextTokens",
                        "maxContextTokens must be positive when set");

        Set<String> declared = variables.stream().map(Variable::name).collect(Collectors.toSet());
        result.addIf(declared.size() != variables.size(), "spec.variables",
                "variable names must be unique");

        Set<String> used = placeholders();
        for (String placeholder : used) {
            result.addIf(!declared.contains(placeholder), "spec.variables",
                    "template uses {{" + placeholder + "}} but declares no such variable");
        }
        for (Variable variable : variables) {
            variable.validate(result);
            result.addIf(!used.contains(variable.name()), "spec.variables",
                    "variable '" + variable.name() + "' is declared but appears in no template");
        }
    }

    /**
     * One declared template variable.
     *
     * @param name         placeholder name, without braces
     * @param description  what the caller should put in it
     * @param required     whether composition fails when it is absent and undefaulted
     * @param defaultValue value used when the caller omits it
     */
    public record Variable(String name, String description, boolean required, Object defaultValue) {

        public Variable {
            Objects.requireNonNull(name, "name");
        }

        void validate(ValidationResult result) {
            result.addIf(!PLACEHOLDER.matcher("{{" + name + "}}").matches(),
                            "spec.variables." + name,
                            "'" + name + "' is not a usable placeholder name"
                                    + " (letters, digits, underscore, dot and hyphen only)")
                    // Rejected rather than tolerated. The runtime treats a defaulted
                    // variable as always satisfied, so `required` would never fire —
                    // the author has expressed an intent the platform cannot honour,
                    // and would find out only by noticing the check never triggers.
                    .addIf(required && defaultValue != null, "spec.variables." + name,
                            "'" + name + "' is both required and defaulted; a default"
                                    + " always satisfies it, so the requirement can never fire");
        }
    }
}
