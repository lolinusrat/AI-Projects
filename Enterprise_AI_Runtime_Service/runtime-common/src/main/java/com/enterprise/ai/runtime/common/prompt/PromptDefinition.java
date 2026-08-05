package com.enterprise.ai.runtime.common.prompt;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * An approved prompt version, exactly as the control plane published it.
 *
 * <p>Immutable, and deliberately so: this instance is shared by every concurrent
 * request resolving the same prompt, straight out of the runtime configuration
 * cache. A stage that could mutate it would corrupt other tenants' requests.
 *
 * <p>The runtime never authors, edits or versions one of these. It resolves a
 * reference to the version the control plane has approved, and composes with it.
 *
 * @param promptId          stable identifier, e.g. {@code customer-summary}
 * @param version           approved version, e.g. {@code v3.1}
 * @param systemTemplate    operator-authored framing; may contain placeholders
 * @param userTemplate      optional operator-authored user-turn template
 * @param requiredVariables variables that must be supplied for composition to succeed
 * @param defaults          fallback values for variables the caller omits
 * @param modelProfile      profile this prompt was approved against; used when the caller names none
 * @param allowCallerSystemPrompt whether a caller may add system framing of its own
 * @param maxContextTokens  ceiling on the composed prompt, enforced by the context builder
 */
public record PromptDefinition(
        String promptId,
        String version,
        String systemTemplate,
        String userTemplate,
        Set<String> requiredVariables,
        Map<String, Object> defaults,
        String modelProfile,
        boolean allowCallerSystemPrompt,
        Integer maxContextTokens) {

    public PromptDefinition {
        Objects.requireNonNull(promptId, "promptId");
        Objects.requireNonNull(version, "version");
        requiredVariables = requiredVariables == null ? Set.of() : Set.copyOf(requiredVariables);
        defaults = defaults == null ? Map.of() : Map.copyOf(defaults);
    }

    /**
     * The synthetic definition used for a literal prompt supplied by the caller.
     *
     * <p>Given a version of {@code inline} rather than a fabricated number, so a
     * governance report can distinguish "ran an approved template" from "ran text
     * an application sent us" by reading one column. Silently minting a
     * version-shaped string here would make ungoverned traffic indistinguishable
     * from governed traffic in exactly the report meant to catch it.
     */
    public static final String INLINE_VERSION = "inline";

    /** Builds the definition standing in for caller-supplied literal prompt text. */
    public static PromptDefinition inline(String text, String modelProfile) {
        return new PromptDefinition("inline", INLINE_VERSION, null, text,
                Set.of(), Map.of(), modelProfile, true, null);
    }

    /** Whether this definition represents caller-supplied text rather than an approved template. */
    public boolean isInline() {
        return INLINE_VERSION.equals(version);
    }

    /** The variables missing from a caller-supplied map, after defaults are applied. */
    public List<String> missingVariables(Map<String, Object> supplied) {
        Map<String, Object> present = supplied == null ? Map.of() : supplied;
        return requiredVariables.stream()
                .filter(name -> !present.containsKey(name) && !defaults.containsKey(name))
                .sorted()
                .toList();
    }
}
