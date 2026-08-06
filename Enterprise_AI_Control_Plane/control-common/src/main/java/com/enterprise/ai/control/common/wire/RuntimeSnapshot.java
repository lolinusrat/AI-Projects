package com.enterprise.ai.control.common.wire;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * One immutable publication of approved configuration.
 *
 * <p>The single artifact this entire plane exists to produce. Everything else —
 * ten registries, an approval workflow, a version manager, an audit log — is
 * machinery for deciding what belongs in this document and proving who agreed to
 * it.
 *
 * <p>Mirrors {@code com.enterprise.ai.runtime.cache.config.RuntimeConfigurationSnapshot}.
 *
 * <h2>Whole snapshot, never incremental</h2>
 *
 * <p>A partial update can apply a new budget alongside an old guardrail policy
 * and leave a runtime in a combination nobody approved and nobody can reproduce.
 * Publishing the whole document means every request sees a set of policies that
 * was approved <em>together</em>, and the version echoed on the response says
 * which set. It also makes the consumer trivial: swap one reference, no merge
 * logic, no ordering assumptions, no partial-apply failure mode.
 *
 * <h2>One environment per snapshot</h2>
 *
 * <p>The runtime is deployed per environment and refuses a snapshot stamped with
 * another one. Assembling per environment here is what makes that refusal a
 * belt-and-braces check rather than the only thing standing between staging
 * policy and production traffic.
 *
 * @param version         this publication's identifier, echoed by the runtime for audit
 * @param environment     the environment this snapshot is approved for
 * @param publishedAt     when this plane produced it
 * @param prompts         approved prompt versions, by prompt id
 * @param currentVersions the version served when a caller pins none, by prompt id
 * @param modelProfiles   published profiles, by name
 * @param policyBindings  layered policy rules, applied most-specific first
 * @param agents          approved agents, by agent id; ignored by runtimes that predate the field
 */
public record RuntimeSnapshot(
        String version,
        String environment,
        Instant publishedAt,
        Map<String, List<RuntimePromptDefinition>> prompts,
        Map<String, String> currentVersions,
        Map<String, RuntimeModelProfile> modelProfiles,
        List<PolicyBinding> policyBindings,
        Map<String, RuntimeAgentDefinition> agents) {

    public RuntimeSnapshot {
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(environment, "environment");
        publishedAt = publishedAt == null ? Instant.now() : publishedAt;
        prompts = prompts == null ? Map.of() : Map.copyOf(prompts);
        currentVersions = currentVersions == null ? Map.of() : Map.copyOf(currentVersions);
        modelProfiles = modelProfiles == null ? Map.of() : Map.copyOf(modelProfiles);
        agents = agents == null ? Map.of() : Map.copyOf(agents);
        // Sorted at publication, so the consumer walks the list in precedence
        // order without re-sorting on its request path — and so two snapshots
        // with the same content serialize identically and hash the same.
        policyBindings = policyBindings == null ? List.of()
                : policyBindings.stream()
                        .sorted(Comparator.comparingInt(PolicyBinding::specificity).reversed()
                                .thenComparing(PolicyBinding::sortKey))
                        .toList();
    }

    /** Total governed objects in this publication, for metrics and the publish log line. */
    public int size() {
        return prompts.values().stream().mapToInt(List::size).sum()
                + modelProfiles.size() + policyBindings.size() + agents.size();
    }

    /**
     * A policy rule and the scope it applies to.
     *
     * <p>A null selector field means "any". Each policy field is independently
     * nullable, so a binding may override exactly the one policy it means to and
     * inherit the rest from a broader binding.
     *
     * <p>This layering is why an application can set a platform-wide guardrail
     * default once and a single high-risk use case can tighten only that,
     * without restating the budget, routing and evaluation rules it was happy
     * with. Restating them is how a general default silently stops applying to
     * the team that copied it a year ago.
     *
     * @param application  application this binding applies to, or null for any
     * @param useCase      use case this binding applies to, or null for any
     * @param modelProfile profile this binding applies to, or null for any
     */
    public record PolicyBinding(
            String application,
            String useCase,
            String modelProfile,
            RuntimeRoutingPolicy routing,
            RuntimeBudgetPolicy budget,
            RuntimeGuardrailPolicy guardrail,
            RuntimeEvaluationPolicy evaluation,
            RuntimeApprovalPolicy approval,
            RuntimeCachePolicy cache) {

        /** How many selector fields this binding constrains; higher wins. */
        public int specificity() {
            int score = 0;
            if (application != null) {
                score++;
            }
            if (useCase != null) {
                score++;
            }
            if (modelProfile != null) {
                score++;
            }
            return score;
        }

        /**
         * Tie-break for bindings of equal specificity.
         *
         * <p>Only a determinism device. Two bindings at the same specificity
         * should not both match a request — the assembler rejects that — but a
         * stable order means a snapshot's bytes depend on its content alone,
         * which is what lets the publisher skip a republish that would change
         * nothing.
         */
        String sortKey() {
            return String.valueOf(application) + '|' + useCase + '|' + modelProfile;
        }

        /** Whether this binding constrains nothing, i.e. it is the platform-wide default. */
        public boolean isGlobal() {
            return specificity() == 0;
        }
    }
}
