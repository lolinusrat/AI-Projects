package com.enterprise.ai.control.common.audit;

import com.enterprise.ai.control.common.identity.Actor;
import com.enterprise.ai.control.common.identity.ConfigurationKind;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * An immutable record of something that changed, and who changed it.
 *
 * <p>Distinct from {@link com.enterprise.ai.control.common.event.ControlPlaneEvent}
 * in a way worth being precise about. An event is a notification: best-effort,
 * possibly lost, addressed to other systems. An audit record is evidence: written
 * in the same transaction as the change it describes, never deleted, addressed
 * to whoever asks in three years why a guardrail was weakened. They are produced
 * by the same operations and are not substitutes.
 *
 * <p>{@code before} and {@code after} hold the canonical serialization of the
 * specification on each side of the change. Storing both, rather than a diff,
 * costs storage and buys the ability to reconstruct exactly what a reviewer was
 * looking at — a diff is only interpretable if you still have one of the sides
 * it was computed from.
 *
 * @param eventId       unique id
 * @param occurredAt    when the change was committed
 * @param actorSubject  who did it
 * @param actorName     their display name at the time
 * @param actorRoles    roles their token asserted at the time
 * @param action        what they did
 * @param kind          which registry, when the change concerns one
 * @param objectId      the object, when the change concerns one
 * @param version       the version, when the change concerns one
 * @param before        canonical specification before the change
 * @param after         canonical specification after it
 * @param reason        the justification the actor supplied
 * @param correlationId ties this to the request and to any events it emitted
 * @param attributes    anything else worth recording, e.g. the snapshot checksum
 */
public record AuditEvent(
        UUID eventId,
        Instant occurredAt,
        String actorSubject,
        String actorName,
        String actorRoles,
        AuditAction action,
        ConfigurationKind kind,
        String objectId,
        String version,
        String before,
        String after,
        String reason,
        String correlationId,
        Map<String, String> attributes) {

    public AuditEvent {
        attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
    }

    /** Starts a record for {@code action} performed by {@code actor}. */
    public static Builder by(Actor actor, AuditAction action, String correlationId, Instant now) {
        return new Builder(actor, action, correlationId, now);
    }

    /** Fluent construction, because most call sites set four of fourteen fields. */
    public static final class Builder {

        private final Actor actor;
        private final AuditAction action;
        private final String correlationId;
        private final Instant occurredAt;
        private ConfigurationKind kind;
        private String objectId;
        private String version;
        private String before;
        private String after;
        private String reason;
        private Map<String, String> attributes = Map.of();

        private Builder(Actor actor, AuditAction action, String correlationId, Instant occurredAt) {
            this.actor = actor;
            this.action = action;
            this.correlationId = correlationId;
            this.occurredAt = occurredAt;
        }

        public Builder on(ConfigurationKind configurationKind, String id, String versionNumber) {
            this.kind = configurationKind;
            this.objectId = id;
            this.version = versionNumber;
            return this;
        }

        public Builder changing(String beforeSpec, String afterSpec) {
            this.before = beforeSpec;
            this.after = afterSpec;
            return this;
        }

        public Builder because(String justification) {
            this.reason = justification;
            return this;
        }

        public Builder with(Map<String, String> extra) {
            this.attributes = extra;
            return this;
        }

        public AuditEvent build() {
            return new AuditEvent(UUID.randomUUID(), occurredAt, actor.subject(), actor.displayName(),
                    String.join(",", actor.roles()), action, kind, objectId, version,
                    before, after, reason, correlationId, attributes);
        }
    }
}
