package com.enterprise.ai.control.registry.entity;

import com.enterprise.ai.control.common.domain.ConfigurationObject;
import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.identity.SemanticVersion;
import jakarta.persistence.Column;
import jakarta.persistence.Convert;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.Map;

/**
 * The registry entry for one governed object.
 *
 * <p>Keyed by {@code kind:objectId} — the same string {@link
 * com.enterprise.ai.control.common.identity.ConfigurationRef} renders. A natural
 * key rather than a surrogate one, because every foreign reference in this model
 * is already expressed that way, and because a human reading the table can tell
 * what a row is without a join.
 *
 * <p>Carries the {@code @Version} column. Two publications racing to move the
 * current pointer of the same object is not hypothetical — a scheduled
 * deprecation sweep and an operator's rollback will eventually meet — and
 * without optimistic locking one of them silently wins.
 */
@Entity
@Table(name = "configuration_objects", indexes = {
        @Index(name = "idx_configuration_objects_kind", columnList = "kind"),
        @Index(name = "idx_configuration_objects_owner", columnList = "owner")
})
public class ConfigurationObjectEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false, length = 250)
    private String id;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, updatable = false, length = 40)
    private ConfigurationKind kind;

    @Column(name = "object_id", nullable = false, updatable = false, length = 200)
    private String objectId;

    @Column(name = "display_name", length = 300)
    private String displayName;

    @Column(name = "owner", length = 200)
    private String owner;

    @Convert(converter = JsonMapConverter.class)
    @Column(name = "labels", columnDefinition = "text")
    private Map<String, String> labels;

    /**
     * The current pointer, stored as three integers.
     *
     * <p>Not as a string. {@code "1.10.0"} sorts before {@code "1.9.0"}
     * lexically, and the first place that bites is a "latest version" query that
     * quietly stops advancing after a project reaches version ten.
     */
    @Column(name = "current_major")
    private Integer currentMajor;

    @Column(name = "current_minor")
    private Integer currentMinor;

    @Column(name = "current_patch")
    private Integer currentPatch;

    @Column(name = "latest_major")
    private Integer latestMajor;

    @Column(name = "latest_minor")
    private Integer latestMinor;

    @Column(name = "latest_patch")
    private Integer latestPatch;

    @Column(name = "created_by", nullable = false, updatable = false, length = 200)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Version
    @Column(name = "lock_version", nullable = false)
    private long lockVersion;

    protected ConfigurationObjectEntity() {
        // for JPA
    }

    /** The primary key for a kind and identifier, e.g. {@code prompts:customer-summary}. */
    public static String idOf(ConfigurationKind kind, String objectId) {
        return kind.path() + ":" + objectId;
    }

    public static ConfigurationObjectEntity from(ConfigurationObject object) {
        ConfigurationObjectEntity entity = new ConfigurationObjectEntity();
        entity.id = idOf(object.kind(), object.objectId());
        entity.kind = object.kind();
        entity.objectId = object.objectId();
        entity.apply(object);
        entity.createdBy = object.createdBy();
        entity.createdAt = object.createdAt();
        return entity;
    }

    /** Copies the mutable state of a domain object onto this row. */
    public ConfigurationObjectEntity apply(ConfigurationObject object) {
        this.displayName = object.displayName();
        this.owner = object.owner();
        this.labels = object.labels();
        this.currentMajor = object.currentVersion() == null ? null : object.currentVersion().major();
        this.currentMinor = object.currentVersion() == null ? null : object.currentVersion().minor();
        this.currentPatch = object.currentVersion() == null ? null : object.currentVersion().patch();
        this.latestMajor = object.latestVersion() == null ? null : object.latestVersion().major();
        this.latestMinor = object.latestVersion() == null ? null : object.latestVersion().minor();
        this.latestPatch = object.latestVersion() == null ? null : object.latestVersion().patch();
        this.updatedAt = object.updatedAt();
        return this;
    }

    public ConfigurationObject toDomain() {
        return new ConfigurationObject(kind, objectId, displayName, owner,
                labels == null ? Map.of() : labels,
                version(currentMajor, currentMinor, currentPatch),
                version(latestMajor, latestMinor, latestPatch),
                createdBy, createdAt, updatedAt);
    }

    private static SemanticVersion version(Integer major, Integer minor, Integer patch) {
        return major == null ? null : new SemanticVersion(major, minor, patch);
    }

    public String getId() {
        return id;
    }

    public ConfigurationKind getKind() {
        return kind;
    }

    public String getObjectId() {
        return objectId;
    }
}
