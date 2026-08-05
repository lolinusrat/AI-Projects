package com.enterprise.ai.control.common.lifecycle;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * The state every configuration version moves through, and the only transitions
 * allowed between them.
 *
 * <pre>
 *   DRAFT ──▶ UNDER_REVIEW ──▶ APPROVED ──▶ PUBLISHED ──▶ DEPRECATED ──▶ ARCHIVED
 *     ▲            │                                          │
 *     └── rejected ┘                            rollback ─────┘
 * </pre>
 *
 * <p>The transition table lives here rather than in the service that performs
 * the transition. A workflow encoded as a sequence of {@code if} statements
 * spread across an approve method, a publish method and a rollback method is a
 * workflow that will eventually permit a path nobody intended — and this is the
 * one place in the platform where "how did that reach production" must have an
 * answer.
 */
public enum LifecycleState {

    /** Being authored. The only state in which a version's specification may change. */
    DRAFT,

    /** Submitted; awaiting a reviewer's decision. Frozen from here on. */
    UNDER_REVIEW,

    /** A reviewer accepted it. Eligible for publication, not yet in any snapshot. */
    APPROVED,

    /** Live: included in runtime configuration snapshots. */
    PUBLISHED,

    /** Superseded by a newer published version. Still resolvable, and still rollback-able. */
    DEPRECATED,

    /** Terminal. Retained for audit, excluded from every snapshot and every lookup. */
    ARCHIVED;

    private static final Map<LifecycleState, Set<LifecycleState>> TRANSITIONS = Map.of(
            DRAFT, EnumSet.of(UNDER_REVIEW, ARCHIVED),
            // Back to DRAFT is a reviewer requesting changes; it is the only way
            // a frozen version becomes editable again, and it necessarily creates
            // a new version rather than reopening this one.
            UNDER_REVIEW, EnumSet.of(APPROVED, DRAFT, ARCHIVED),
            APPROVED, EnumSet.of(PUBLISHED, ARCHIVED),
            PUBLISHED, EnumSet.of(DEPRECATED, ARCHIVED),
            // DEPRECATED → PUBLISHED is rollback, and it deliberately reuses the
            // ordinary publish path. Rollback that took a shortcut around
            // approval would be the one production change with no reviewer on it.
            DEPRECATED, EnumSet.of(PUBLISHED, ARCHIVED),
            ARCHIVED, EnumSet.noneOf(LifecycleState.class));

    /** Whether this version's specification may still be edited in place. */
    public boolean isMutable() {
        return this == DRAFT;
    }

    /** Whether this version may be included in a runtime configuration snapshot. */
    public boolean isRuntimeVisible() {
        return this == PUBLISHED;
    }

    /** Whether a publication may promote this version. */
    public boolean isPublishable() {
        return this == APPROVED || this == DEPRECATED;
    }

    /** Whether any transition remains. */
    public boolean isTerminal() {
        return TRANSITIONS.get(this).isEmpty();
    }

    public boolean canTransitionTo(LifecycleState target) {
        return target != null && TRANSITIONS.get(this).contains(target);
    }

    /** The states reachable in one step. */
    public Set<LifecycleState> allowedTransitions() {
        return Set.copyOf(TRANSITIONS.get(this));
    }

    /**
     * Asserts a transition is legal.
     *
     * @throws IllegalLifecycleTransitionException if it is not
     */
    public void requireTransitionTo(LifecycleState target) {
        if (!canTransitionTo(target)) {
            throw new IllegalLifecycleTransitionException(this, target);
        }
    }
}
