package com.enterprise.ai.control.audit.entity;

import com.enterprise.ai.control.common.audit.AuditAction;
import com.enterprise.ai.control.common.audit.AuditEvent;
import com.enterprise.ai.control.common.identity.ConfigurationKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * One audit row.
 *
 * <p>Has no setters and no {@code @Version}. Both omissions are the design: an
 * audit row is written once and never updated, so there is nothing to lock and
 * nothing to mutate. The absence of a mutator is a weaker guarantee than the
 * database revoking {@code UPDATE} and {@code DELETE} from the application role
 * — which the deployment guide instructs — but it removes the accidental path,
 * which is the one that actually gets taken.
 *
 * <p>Enums are stored as strings. An ordinal column saves a few bytes and
 * silently reinterprets six years of history the first time someone inserts a
 * constant in the middle of an enum.
 */
@Entity
@Table(name = "audit_events")
public class AuditEventEntity {

    @Id
    @Column(name = "event_id", nullable = false, updatable = false)
    private UUID eventId;

    @Column(name = "occurred_at", nullable = false, updatable = false)
    private Instant occurredAt;

    @Column(name = "actor_subject", nullable = false, updatable = false, length = 200)
    private String actorSubject;

    @Column(name = "actor_name", updatable = false, length = 200)
    private String actorName;

    @Column(name = "actor_roles", updatable = false, length = 500)
    private String actorRoles;

    @Enumerated(EnumType.STRING)
    @Column(name = "action", nullable = false, updatable = false, length = 50)
    private AuditAction action;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", updatable = false, length = 40)
    private ConfigurationKind kind;

    @Column(name = "object_id", updatable = false, length = 200)
    private String objectId;

    @Column(name = "version", updatable = false, length = 30)
    private String version;

    @Column(name = "before_spec", updatable = false, columnDefinition = "text")
    private String beforeSpec;

    @Column(name = "after_spec", updatable = false, columnDefinition = "text")
    private String afterSpec;

    @Column(name = "reason", updatable = false, length = 2000)
    private String reason;

    @Column(name = "correlation_id", updatable = false, length = 100)
    private String correlationId;

    @Column(name = "attributes", updatable = false, columnDefinition = "text")
    private String attributes;

    protected AuditEventEntity() {
        // for JPA
    }

    private AuditEventEntity(AuditEvent event, String serializedAttributes) {
        this.eventId = event.eventId();
        this.occurredAt = event.occurredAt();
        this.actorSubject = event.actorSubject();
        this.actorName = event.actorName();
        this.actorRoles = event.actorRoles();
        this.action = event.action();
        this.kind = event.kind();
        this.objectId = event.objectId();
        this.version = event.version();
        this.beforeSpec = event.before();
        this.afterSpec = event.after();
        this.reason = event.reason();
        this.correlationId = event.correlationId();
        this.attributes = serializedAttributes;
    }

    /**
     * Maps a domain event onto a row.
     *
     * @param serializedAttributes the attribute map, already rendered as JSON by
     *                             the caller — the entity holds no mapper of its own
     */
    public static AuditEventEntity from(AuditEvent event, String serializedAttributes) {
        return new AuditEventEntity(event, serializedAttributes);
    }

    /**
     * Maps a row back to a domain event.
     *
     * @param deserializedAttributes the attribute map, already parsed by the caller
     */
    public AuditEvent toDomain(Map<String, String> deserializedAttributes) {
        return new AuditEvent(eventId, occurredAt, actorSubject, actorName, actorRoles, action,
                kind, objectId, version, beforeSpec, afterSpec, reason, correlationId,
                deserializedAttributes);
    }

    public UUID getEventId() {
        return eventId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getAttributes() {
        return attributes;
    }
}
