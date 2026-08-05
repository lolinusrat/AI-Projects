package com.enterprise.ai.control.common.wire;

import java.util.Map;
import java.util.Set;

/**
 * An approved prompt version, as the Runtime Service receives it.
 *
 * <p>Mirrors {@code com.enterprise.ai.runtime.common.prompt.PromptDefinition}
 * field for field. Note what is absent: no owner, no change reason, no approver,
 * no lifecycle state. The runtime needs to compose a prompt, not to explain how
 * it came to be approved — and shipping the governance metadata would put
 * reviewer names into every execution-plane log line for no purpose.
 *
 * @param promptId                stable identifier
 * @param version                 the approved version
 * @param systemTemplate          operator-authored framing
 * @param userTemplate            optional user-turn template
 * @param requiredVariables       variables composition fails without
 * @param defaults                fallback values for omitted variables
 * @param modelProfile            profile this prompt was approved against
 * @param allowCallerSystemPrompt whether a caller may add framing of its own
 * @param maxContextTokens        ceiling on the composed prompt
 */
public record RuntimePromptDefinition(
        String promptId,
        String version,
        String systemTemplate,
        String userTemplate,
        Set<String> requiredVariables,
        Map<String, Object> defaults,
        String modelProfile,
        boolean allowCallerSystemPrompt,
        Integer maxContextTokens) {

    public RuntimePromptDefinition {
        requiredVariables = requiredVariables == null ? Set.of() : Set.copyOf(requiredVariables);
        defaults = defaults == null ? Map.of() : Map.copyOf(defaults);
    }
}
