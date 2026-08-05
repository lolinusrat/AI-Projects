package com.enterprise.ai.control.common.identity;

import java.util.Objects;
import java.util.Set;

/**
 * Who performed an operation.
 *
 * <p>Passed explicitly into every mutating call rather than read from a thread
 * local inside the service. Two reasons, and the second is the one that matters:
 * a service that reaches into a security context cannot be unit-tested without
 * standing one up, and — far worse — an asynchronous or scheduled publication
 * runs on a thread where that context is empty, which is precisely when the
 * audit record would silently record "system" for a change a person made.
 *
 * @param subject     stable identifier from the token, e.g. the OIDC {@code sub}
 * @param displayName human-readable name, for audit reports read by people
 * @param roles       roles asserted by the token at the time of the operation
 */
public record Actor(String subject, String displayName, Set<String> roles) {

    /**
     * The actor recorded for work the plane initiates itself — scheduled
     * deprecation sweeps and the like.
     *
     * <p>It exists so that "no human did this" is a statement the audit trail
     * makes explicitly, rather than something a reader infers from a null.
     */
    public static final Actor SYSTEM = new Actor("system", "Control Plane", Set.of("SYSTEM"));

    public Actor {
        Objects.requireNonNull(subject, "subject");
        if (subject.isBlank()) {
            throw new IllegalArgumentException("actor subject must not be blank");
        }
        displayName = displayName == null || displayName.isBlank() ? subject : displayName;
        roles = roles == null ? Set.of() : Set.copyOf(roles);
    }

    public static Actor of(String subject) {
        return new Actor(subject, subject, Set.of());
    }

    public boolean hasRole(String role) {
        return roles.contains(role);
    }

    /**
     * Whether this actor is the same person as another.
     *
     * <p>Used by the approval workflow to enforce separation of duties. Compares
     * subjects only: the display name and the role set both change over time, and
     * an author who was promoted between writing a draft and reviewing it is
     * still the author.
     */
    public boolean isSamePersonAs(Actor other) {
        return other != null && subject.equals(other.subject);
    }
}
