package com.enterprise.ai.control.common.identity;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Every kind of governed object this plane owns.
 *
 * <p>The ten registries in the architecture diagram are ten values of this enum,
 * not ten subsystems. They differ only in the shape of the specification they
 * carry; identity, semantic versioning, the approval lifecycle, the audit trail
 * and the publication rules are identical across all of them, and are
 * implemented exactly once. Adding an eleventh registry is a value here plus a
 * spec record — not a new module, table, repository and controller.
 *
 * @see com.enterprise.ai.control.common.spec.ConfigurationSpec
 */
public enum ConfigurationKind {

    /** A deployed application that consumes the platform. */
    APPLICATION("applications", false),

    /** One AI use case within an application; the binding point for every policy. */
    USE_CASE("use-cases", true),

    /** An operator-authored prompt template. */
    PROMPT("prompts", true),

    /** A concrete vendor model the enterprise has approved for use. */
    MODEL("models", false),

    /** The logical execution envelope callers name instead of a vendor model. */
    MODEL_PROFILE("model-profiles", true),

    /** How a profile is executed: timeouts, attempts, fallback. */
    ROUTING_POLICY("routing-policies", true),

    /** Which safety checks run, and what a violation does. */
    GUARDRAIL_POLICY("guardrail-policies", true),

    /** Spend and volume ceilings. */
    BUDGET_POLICY("budget-policies", true),

    /** What is measured about a response, and whether it may block one. */
    EVALUATION_POLICY("evaluation-policies", true),

    /** A registered agent: its workflow, tool permissions and memory policy. */
    AGENT("agents", true);

    private final String path;
    private final boolean publishedToRuntime;

    ConfigurationKind(String path, boolean publishedToRuntime) {
        this.path = path;
        this.publishedToRuntime = publishedToRuntime;
    }

    /** The URL segment this kind is served under, e.g. {@code model-profiles}. */
    public String path() {
        return path;
    }

    /**
     * Whether an approved version of this kind reaches a runtime snapshot.
     *
     * <p>{@link #APPLICATION} and {@link #MODEL} are false, and the asymmetry is
     * the point. An application record exists so the platform knows who to bill
     * and who to page; a model record exists so a profile can be validated
     * against real vendor capabilities. Neither is something the runtime needs at
     * request time, and shipping them would hand the execution plane vendor
     * knowledge the gateway exists to keep from it.
     */
    public boolean isPublishedToRuntime() {
        return publishedToRuntime;
    }

    /** Resolves a kind from its URL segment. */
    public static Optional<ConfigurationKind> fromPath(String path) {
        return Arrays.stream(values())
                .filter(kind -> kind.path.equals(path == null ? null : path.toLowerCase(Locale.ROOT)))
                .findFirst();
    }
}
