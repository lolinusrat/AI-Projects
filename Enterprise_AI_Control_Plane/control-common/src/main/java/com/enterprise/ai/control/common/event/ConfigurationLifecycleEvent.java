package com.enterprise.ai.control.common.event;

import com.enterprise.ai.control.common.domain.ConfigurationVersion;
import com.enterprise.ai.control.common.identity.Actor;
import com.enterprise.ai.control.common.identity.ConfigurationKind;
import java.time.Instant;
import java.util.UUID;

/**
 * A governed object moved through its lifecycle.
 *
 * <p>One event type covers every registry and every transition, and {@link #type()}
 * composes the name a consumer routes on — {@code PromptApproved},
 * {@code ModelProfilePublished}, {@code UseCaseRegistered}. Ten event classes per
 * registry would have produced the same strings with sixty more files and the
 * standing risk that one registry emits {@code PromptApproved} and another
 * {@code BudgetPolicyWasApproved}.
 *
 * @param eventId       unique id for deduplication
 * @param occurredAt    when the transition happened
 * @param actor         subject responsible
 * @param correlationId ties this to the request that caused it
 * @param kind          which registry
 * @param objectId      the object
 * @param version       the version that moved, absent for {@link Action#REGISTERED}
 * @param action        what happened
 * @param reason        why, when the caller supplied one
 */
public record ConfigurationLifecycleEvent(
        UUID eventId,
        Instant occurredAt,
        String actor,
        String correlationId,
        ConfigurationKind kind,
        String objectId,
        String version,
        Action action,
        String reason) implements ControlPlaneEvent {

    /**
     * Builds the event for a transition that just happened to {@code version}.
     */
    public static ConfigurationLifecycleEvent of(ConfigurationVersion version, Action action,
                                                 Actor actor, String correlationId, String reason,
                                                 Instant now) {
        return new ConfigurationLifecycleEvent(UUID.randomUUID(), now, actor.subject(), correlationId,
                version.kind(), version.objectId(), version.version().toString(), action, reason);
    }

    /** Builds the event for a newly registered object, which has no version yet. */
    public static ConfigurationLifecycleEvent registered(ConfigurationKind kind, String objectId,
                                                         Actor actor, String correlationId,
                                                         Instant now) {
        return new ConfigurationLifecycleEvent(UUID.randomUUID(), now, actor.subject(), correlationId,
                kind, objectId, null, Action.REGISTERED, null);
    }

    /**
     * {@inheritDoc}
     *
     * <p>{@code PROMPT} + {@code APPROVED} becomes {@code PromptApproved};
     * {@code MODEL_PROFILE} + {@code PUBLISHED} becomes {@code ModelProfilePublished}.
     */
    @Override
    public String type() {
        return ControlPlaneEvent.pascalCase(kind.name()) + ControlPlaneEvent.pascalCase(action.name());
    }

    /** What happened to a version. */
    public enum Action {

        /** The object was registered; no version exists yet. */
        REGISTERED,

        /** A new immutable version was authored. */
        CREATED,

        /** A draft was submitted and frozen. */
        SUBMITTED,

        /** A reviewer accepted it. */
        APPROVED,

        /** A reviewer sent it back to its author. */
        REJECTED,

        /** It entered a published snapshot. */
        PUBLISHED,

        /** It was superseded by a newer published version. */
        DEPRECATED,

        /** A previously deprecated version was made current again. */
        ROLLED_BACK,

        /** It was retired permanently. */
        ARCHIVED
    }
}
