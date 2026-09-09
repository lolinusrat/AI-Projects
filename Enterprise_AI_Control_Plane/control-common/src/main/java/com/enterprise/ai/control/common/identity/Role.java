package com.enterprise.ai.control.common.identity;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * The roles this plane recognises, and what each may do.
 *
 * <p>Domain vocabulary, not a Spring Security detail — which is why it lives in
 * the shared kernel and not in {@code control-security}. That module's job is to
 * turn a JWT claim into one of these; deciding what the role then permits is a
 * governance question, and putting the answer behind a web dependency would make
 * it untestable without one.
 *
 * <h2>The rule the whole model exists for</h2>
 *
 * <p>{@link #PROMPT_AUTHOR} and {@link #APPLICATION_OWNER} can author but not
 * approve. {@link #REVIEWER} can approve but not publish. Nobody except
 * {@link #PLATFORM_ADMIN} can publish a snapshot. Separation of duties is
 * expressed as three roles that each hold one third of the path to production —
 * and enforced a second time in the domain, where
 * {@link com.enterprise.ai.control.common.domain.ConfigurationVersion#approve}
 * refuses an approver who is the author regardless of role.
 */
public enum Role {

    /** Operates the plane itself. The only role that may publish to the fleet. */
    PLATFORM_ADMIN(EnumSet.allOf(Permission.class), null, null),

    /**
     * Designs the platform's shared configuration: profiles, routing, models.
     *
     * <p>Authors and approves the technical registries, and deliberately not
     * guardrails or budgets — those belong to security and to the application's
     * owner respectively.
     */
    AI_ARCHITECT(
            EnumSet.of(Permission.READ, Permission.REGISTER, Permission.AUTHOR, Permission.SUBMIT,
                    Permission.APPROVE, Permission.PUBLISH_VERSION, Permission.ARCHIVE),
            EnumSet.of(ConfigurationKind.MODEL, ConfigurationKind.MODEL_PROFILE,
                    ConfigurationKind.ROUTING_POLICY, ConfigurationKind.EVALUATION_POLICY,
                    ConfigurationKind.AGENT, ConfigurationKind.PROMPT),
            EnumSet.of(ConfigurationKind.MODEL, ConfigurationKind.MODEL_PROFILE,
                    ConfigurationKind.ROUTING_POLICY, ConfigurationKind.EVALUATION_POLICY,
                    ConfigurationKind.AGENT)),

    /** Writes prompts. Authors only — a prompt author never approves their own work. */
    PROMPT_AUTHOR(
            EnumSet.of(Permission.READ, Permission.AUTHOR, Permission.SUBMIT),
            EnumSet.of(ConfigurationKind.PROMPT),
            EnumSet.noneOf(ConfigurationKind.class)),

    /** Reviews and approves changes across every registry except security-owned ones. */
    REVIEWER(
            EnumSet.of(Permission.READ, Permission.APPROVE),
            EnumSet.noneOf(ConfigurationKind.class),
            EnumSet.of(ConfigurationKind.PROMPT, ConfigurationKind.USE_CASE,
                    ConfigurationKind.APPLICATION, ConfigurationKind.MODEL,
                    ConfigurationKind.MODEL_PROFILE, ConfigurationKind.ROUTING_POLICY,
                    ConfigurationKind.EVALUATION_POLICY, ConfigurationKind.AGENT)),

    /**
     * Owns guardrails.
     *
     * <p>The only role that may approve a guardrail policy, which is what stops a
     * team from relaxing its own safety controls to unblock a release. The
     * approval workflow tightens this further for elevated and critical
     * severities.
     */
    SECURITY_ADMINISTRATOR(
            EnumSet.of(Permission.READ, Permission.READ_AUDIT, Permission.REGISTER,
                    Permission.AUTHOR, Permission.SUBMIT, Permission.APPROVE,
                    Permission.PUBLISH_VERSION, Permission.ARCHIVE),
            EnumSet.of(ConfigurationKind.GUARDRAIL_POLICY),
            EnumSet.of(ConfigurationKind.GUARDRAIL_POLICY, ConfigurationKind.BUDGET_POLICY,
                    ConfigurationKind.AGENT)),

    /** Owns one application: registers it, authors its use cases, sets its budgets. */
    APPLICATION_OWNER(
            EnumSet.of(Permission.READ, Permission.REGISTER, Permission.AUTHOR, Permission.SUBMIT),
            EnumSet.of(ConfigurationKind.APPLICATION, ConfigurationKind.USE_CASE,
                    ConfigurationKind.BUDGET_POLICY, ConfigurationKind.PROMPT),
            EnumSet.noneOf(ConfigurationKind.class)),

    /** Reads everything, including the audit trail. Changes nothing. */
    AUDITOR(
            EnumSet.of(Permission.READ, Permission.READ_AUDIT),
            EnumSet.noneOf(ConfigurationKind.class),
            EnumSet.noneOf(ConfigurationKind.class));

    private final Set<Permission> permissions;
    private final Set<ConfigurationKind> authorable;
    private final Set<ConfigurationKind> approvable;

    /**
     * @param authorable registries this role may author in; null means all
     * @param approvable registries this role may approve in; null means all
     */
    Role(Set<Permission> permissions, Set<ConfigurationKind> authorable,
         Set<ConfigurationKind> approvable) {
        this.permissions = Set.copyOf(permissions);
        this.authorable = authorable == null ? Set.of() : Set.copyOf(authorable);
        this.approvable = approvable == null ? Set.of() : Set.copyOf(approvable);
    }

    /** Whether this role holds a permission at all, before any registry scoping. */
    public boolean can(Permission permission) {
        return permissions.contains(permission);
    }

    /** Whether this role may author in a registry. */
    public boolean mayAuthor(ConfigurationKind kind) {
        return can(Permission.AUTHOR) && (unscoped() || authorable.contains(kind));
    }

    /** Whether this role may approve in a registry. */
    public boolean mayApprove(ConfigurationKind kind) {
        return can(Permission.APPROVE) && (unscoped() || approvable.contains(kind));
    }

    /** Whether this role may register new objects in a registry. */
    public boolean mayRegister(ConfigurationKind kind) {
        return can(Permission.REGISTER) && (unscoped() || authorable.contains(kind));
    }

    /**
     * {@link #PLATFORM_ADMIN} holds every permission and no registry scoping.
     *
     * <p>Detected by permission rather than by naming the constant, so a second
     * unrestricted role would behave correctly without editing this method.
     */
    private boolean unscoped() {
        return permissions.size() == Permission.values().length;
    }

    public Set<Permission> permissions() {
        return permissions;
    }

    /**
     * Resolves a role from a token claim.
     *
     * <p>Tolerant of the spellings identity providers actually emit:
     * {@code prompt-author}, {@code PROMPT_AUTHOR}, {@code ROLE_PROMPT_AUTHOR}.
     * An unrecognised claim yields empty rather than a default, because the only
     * safe default is no role.
     */
    public static Optional<Role> fromClaim(String claim) {
        if (claim == null || claim.isBlank()) {
            return Optional.empty();
        }
        String normalized = claim.trim().toUpperCase(Locale.ROOT)
                .replace('-', '_')
                .replaceFirst("^ROLE_", "");
        return Arrays.stream(values()).filter(role -> role.name().equals(normalized)).findFirst();
    }
}
