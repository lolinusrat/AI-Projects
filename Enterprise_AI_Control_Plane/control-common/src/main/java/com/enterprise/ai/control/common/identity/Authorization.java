package com.enterprise.ai.control.common.identity;

import com.enterprise.ai.control.common.exception.AuthorizationException;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.stream.Collectors;

/**
 * Turns an actor's role claims into permission decisions.
 *
 * <p>A caller may hold several roles, and holding any one that permits an
 * operation is enough — the union, not the intersection. The alternative reads
 * as "more secure" and is unusable: a platform admin who is also a reviewer
 * would be able to do less than either role alone.
 *
 * <p>Unrecognised claims are dropped rather than rejected. Identity providers
 * emit group memberships that have nothing to do with this platform, and a token
 * carrying twenty groups of which one is {@code REVIEWER} is the normal case,
 * not an attack.
 */
public final class Authorization {

    private Authorization() {
    }

    /** The recognised roles an actor holds. */
    public static Set<Role> rolesOf(Actor actor) {
        return actor.roles().stream()
                .map(Role::fromClaim)
                .flatMap(java.util.Optional::stream)
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Whether any of the actor's roles holds a permission. */
    public static boolean can(Actor actor, Permission permission) {
        return rolesOf(actor).stream().anyMatch(role -> role.can(permission));
    }

    /** Whether any of the actor's roles may author in a registry. */
    public static boolean mayAuthor(Actor actor, ConfigurationKind kind) {
        return anyRole(actor, kind, Role::mayAuthor);
    }

    /** Whether any of the actor's roles may approve in a registry. */
    public static boolean mayApprove(Actor actor, ConfigurationKind kind) {
        return anyRole(actor, kind, Role::mayApprove);
    }

    /** Whether any of the actor's roles may register objects in a registry. */
    public static boolean mayRegister(Actor actor, ConfigurationKind kind) {
        return anyRole(actor, kind, Role::mayRegister);
    }

    /** Asserts a plain permission. */
    public static void require(Actor actor, Permission permission) {
        if (!can(actor, permission)) {
            throw new AuthorizationException(actor.subject(), permission, null);
        }
    }

    /** Asserts a permission scoped to a registry. */
    public static void require(Actor actor, Permission permission, ConfigurationKind kind) {
        boolean allowed = switch (permission) {
            case AUTHOR -> mayAuthor(actor, kind);
            case APPROVE -> mayApprove(actor, kind);
            case REGISTER -> mayRegister(actor, kind);
            default -> can(actor, permission);
        };
        if (!allowed) {
            throw new AuthorizationException(actor.subject(), permission, kind);
        }
    }

    private static boolean anyRole(Actor actor, ConfigurationKind kind,
                                   BiPredicate<Role, ConfigurationKind> test) {
        return rolesOf(actor).stream().anyMatch(role -> test.test(role, kind));
    }
}
