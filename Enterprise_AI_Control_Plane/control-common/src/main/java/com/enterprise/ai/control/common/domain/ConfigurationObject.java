package com.enterprise.ai.control.common.domain;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.identity.SemanticVersion;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * The registry entry for one governed object, across all of its versions.
 *
 * <p>A {@link ConfigurationVersion} is a snapshot of content; this is the
 * identity that content belongs to. The distinction earns its keep in exactly
 * one field: {@link #currentVersion}, the version a caller gets when they name
 * {@code customer-summary} without naming a version. Publishing 2.0.0 moves this
 * pointer; rolling back moves it again. Without a stable object row, "current"
 * would have to be derived by scanning versions for the newest published one —
 * which is wrong the moment a rollback makes an older version current again.
 *
 * @param kind           which registry
 * @param objectId       stable identifier, unique within the kind
 * @param displayName    human-readable name
 * @param owner          accountable subject or team
 * @param labels         free-form metadata for search and reporting
 * @param currentVersion version served when no version is pinned; absent until first publication
 * @param latestVersion  highest version that exists in any state
 * @param createdBy      subject that registered the object
 * @param createdAt      when it was registered
 * @param updatedAt      when any of its versions last changed state
 */
public record ConfigurationObject(
        ConfigurationKind kind,
        String objectId,
        String displayName,
        String owner,
        Map<String, String> labels,
        SemanticVersion currentVersion,
        SemanticVersion latestVersion,
        String createdBy,
        Instant createdAt,
        Instant updatedAt) {

    public ConfigurationObject {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(objectId, "objectId");
        Objects.requireNonNull(createdBy, "createdBy");
        labels = labels == null ? Map.of() : Map.copyOf(labels);
        displayName = displayName == null || displayName.isBlank() ? objectId : displayName;
        createdAt = createdAt == null ? Instant.now() : createdAt;
        updatedAt = updatedAt == null ? createdAt : updatedAt;
    }

    public static ConfigurationObject register(ConfigurationKind kind, String objectId,
                                               String displayName, String owner,
                                               Map<String, String> labels, String createdBy,
                                               Instant now) {
        return new ConfigurationObject(kind, objectId, displayName, owner, labels,
                null, null, createdBy, now, now);
    }

    /** The version resolved when a caller pins none. */
    public Optional<SemanticVersion> current() {
        return Optional.ofNullable(currentVersion);
    }

    /** Whether any version of this object has ever been published. */
    public boolean isLive() {
        return currentVersion != null;
    }

    /** Moves the current pointer, as publication and rollback both do. */
    public ConfigurationObject withCurrentVersion(SemanticVersion version, Instant now) {
        return new ConfigurationObject(kind, objectId, displayName, owner, labels, version,
                highest(latestVersion, version), createdBy, createdAt, now);
    }

    /** Records that a new version exists, without making it current. */
    public ConfigurationObject withLatestVersion(SemanticVersion version, Instant now) {
        return new ConfigurationObject(kind, objectId, displayName, owner, labels, currentVersion,
                highest(latestVersion, version), createdBy, createdAt, now);
    }

    /** Updates the descriptive metadata, which is not itself versioned. */
    public ConfigurationObject withMetadata(String newDisplayName, String newOwner,
                                            Map<String, String> newLabels, Instant now) {
        return new ConfigurationObject(kind, objectId,
                newDisplayName == null ? displayName : newDisplayName,
                newOwner == null ? owner : newOwner,
                newLabels == null ? labels : newLabels,
                currentVersion, latestVersion, createdBy, createdAt, now);
    }

    /**
     * The next version number after this object's highest.
     *
     * <p>Derived from {@code latestVersion} rather than {@code currentVersion}, so
     * that authoring a second draft while the first is still in review produces a
     * distinct number instead of colliding with it.
     */
    public SemanticVersion nextVersion(SemanticVersion.Bump bump) {
        return latestVersion == null ? SemanticVersion.INITIAL : latestVersion.next(bump);
    }

    private static SemanticVersion highest(SemanticVersion left, SemanticVersion right) {
        if (left == null) {
            return right;
        }
        if (right == null) {
            return left;
        }
        return left.compareTo(right) >= 0 ? left : right;
    }
}
