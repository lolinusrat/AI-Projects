package com.enterprise.ai.control.registry.entity;

import com.enterprise.ai.control.common.domain.ConfigurationVersion;
import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.identity.SemanticVersion;
import com.enterprise.ai.control.common.lifecycle.LifecycleState;
import com.enterprise.ai.control.common.spec.ConfigurationSpec;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.UUID;

/**
 * One immutable version of one governed object.
 *
 * <p>The uniqueness constraint on {@code (kind, object_id, major, minor, patch)}
 * is the real enforcement of version immutability. The service checks for a
 * duplicate before inserting, but that check and the insert are two statements,
 * and two concurrent authors can both pass it. Only the database can refuse the
 * second one — and it must, because a second row for {@code 2.1.0} would make
 * every usage record already written against that string ambiguous.
 *
 * <p>The specification is stored as a JSON document rather than shredded into
 * columns per registry. Ten registries with near-identical governance metadata
 * and wholly different payloads is exactly the case where a versioned document
 * store beats twenty tables: the approval workflow, the audit trail and the
 * publication pipeline are written once, and adding a registry adds a spec
 * record rather than a migration, an entity, a repository and a controller.
 */
@Entity
@Table(name = "configuration_versions",
        uniqueConstraints = @UniqueConstraint(
                name = "uq_configuration_versions_natural_key",
                columnNames = {"kind", "object_id", "version_major", "version_minor", "version_patch"}),
        indexes = {
                @Index(name = "idx_configuration_versions_object",
                        columnList = "kind,object_id"),
                // Serves the assembler's primary read: every published version of a
                // kind, in one index scan, on every publication.
                @Index(name = "idx_configuration_versions_state",
                        columnList = "kind,state")
        })
public class ConfigurationVersionEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, updatable = false, length = 40)
    private ConfigurationKind kind;

    @Column(name = "object_id", nullable = false, updatable = false, length = 200)
    private String objectId;

    @Column(name = "version_major", nullable = false, updatable = false)
    private int versionMajor;

    @Column(name = "version_minor", nullable = false, updatable = false)
    private int versionMinor;

    @Column(name = "version_patch", nullable = false, updatable = false)
    private int versionPatch;

    /**
     * The rendered version, e.g. {@code 2.1.0}.
     *
     * <p>Redundant against the three integers and kept anyway: every log line,
     * audit row and error message wants the string, and deriving it in SQL for
     * an operator's ad-hoc query is friction with no upside.
     */
    @Column(name = "version_label", nullable = false, updatable = false, length = 30)
    private String versionLabel;

    @Enumerated(EnumType.STRING)
    @Column(name = "state", nullable = false, length = 30)
    private LifecycleState state;

    @Column(name = "spec", nullable = false, columnDefinition = "text")
    private String spec;

    @Column(name = "spec_checksum", nullable = false, length = 64)
    private String specChecksum;

    @Column(name = "change_reason", length = 2000)
    private String changeReason;

    @Column(name = "created_by", nullable = false, updatable = false, length = 200)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "approved_by", length = 200)
    private String approvedBy;

    @Column(name = "approved_at")
    private Instant approvedAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Version
    @Column(name = "lock_version", nullable = false)
    private long lockVersion;

    protected ConfigurationVersionEntity() {
        // for JPA
    }

    /**
     * Maps a domain version onto a row.
     *
     * @param serializedSpec the canonical specification document, produced by the
     *                       caller's codec — the entity carries no mapper
     */
    public static ConfigurationVersionEntity from(ConfigurationVersion version, String serializedSpec) {
        ConfigurationVersionEntity entity = new ConfigurationVersionEntity();
        entity.id = version.id();
        entity.kind = version.kind();
        entity.objectId = version.objectId();
        entity.versionMajor = version.version().major();
        entity.versionMinor = version.version().minor();
        entity.versionPatch = version.version().patch();
        entity.versionLabel = version.version().toString();
        entity.createdBy = version.createdBy();
        entity.createdAt = version.createdAt();
        entity.apply(version, serializedSpec);
        return entity;
    }

    /** Copies the mutable state of a domain version onto this row. */
    public ConfigurationVersionEntity apply(ConfigurationVersion version, String serializedSpec) {
        this.state = version.state();
        this.spec = serializedSpec;
        this.specChecksum = version.specChecksum();
        this.changeReason = version.changeReason();
        this.approvedBy = version.approvedBy();
        this.approvedAt = version.approvedAt();
        this.publishedAt = version.publishedAt();
        return this;
    }

    /**
     * Maps a row back to a domain version.
     *
     * @param deserializedSpec the parsed specification, produced by the caller's codec
     */
    public ConfigurationVersion toDomain(ConfigurationSpec deserializedSpec) {
        return new ConfigurationVersion(id, kind, objectId,
                new SemanticVersion(versionMajor, versionMinor, versionPatch),
                state, deserializedSpec, specChecksum, changeReason, createdBy, createdAt,
                approvedBy, approvedAt, publishedAt, lockVersion);
    }

    public UUID getId() {
        return id;
    }

    public ConfigurationKind getKind() {
        return kind;
    }

    public String getObjectId() {
        return objectId;
    }

    public String getVersionLabel() {
        return versionLabel;
    }

    public LifecycleState getState() {
        return state;
    }

    public String getSpec() {
        return spec;
    }

    public String getSpecChecksum() {
        return specChecksum;
    }
}
