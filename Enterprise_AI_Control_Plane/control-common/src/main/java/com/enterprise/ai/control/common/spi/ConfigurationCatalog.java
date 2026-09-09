package com.enterprise.ai.control.common.spi;

import com.enterprise.ai.control.common.domain.ConfigurationObject;
import com.enterprise.ai.control.common.domain.ConfigurationVersion;
import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.identity.SemanticVersion;
import java.util.List;
import java.util.Optional;

/**
 * Read-only access to the registries.
 *
 * <p>Exists so the snapshot assembler and the consistency validator can read
 * configuration without depending on the module that writes it. Without this
 * port, {@code control-runtime-config} would import {@code control-registry},
 * and the dependency arrow would run from the thing that must never mutate state
 * toward the thing whose entire job is mutating it.
 *
 * <p>Deliberately narrow. Every method here is one an assembler needs; nothing
 * here can create, transition or delete.
 */
public interface ConfigurationCatalog {

    /** The registry entry for an object, if it is registered. */
    Optional<ConfigurationObject> object(ConfigurationKind kind, String objectId);

    /** Every registered object of a kind. */
    List<ConfigurationObject> objects(ConfigurationKind kind);

    /** A specific version, whatever state it is in. */
    Optional<ConfigurationVersion> version(ConfigurationKind kind, String objectId,
                                           SemanticVersion version);

    /** Every version of an object, newest first. */
    List<ConfigurationVersion> versions(ConfigurationKind kind, String objectId);

    /**
     * Every version of a kind that is currently published.
     *
     * <p>The assembler's primary read. Returns published versions only — a
     * catalog that also returned approved-but-unpublished ones would make
     * "never publish a draft" a rule the assembler has to remember rather than
     * one it cannot break.
     */
    List<ConfigurationVersion> publishedVersions(ConfigurationKind kind);

    /**
     * Every version of a kind a caller may still resolve: published or deprecated.
     *
     * <p>Wider than {@link #publishedVersions} by exactly one state, and the
     * difference is what makes version pinning work. A prompt at 3.0.0 does not
     * invalidate the callers who explicitly asked for 2.4.0 and have not
     * migrated; deprecation says "stop choosing this", not "this no longer
     * exists". Archiving is the operation that means the latter.
     */
    List<ConfigurationVersion> resolvableVersions(ConfigurationKind kind);

    /**
     * The version an object resolves to when no version is pinned.
     *
     * <p>Follows the object's current pointer, so a rollback is reflected here
     * immediately and without recomputation.
     */
    Optional<ConfigurationVersion> currentVersion(ConfigurationKind kind, String objectId);

    /** Whether an object exists at all, for reference checks that need no content. */
    default boolean exists(ConfigurationKind kind, String objectId) {
        return object(kind, objectId).isPresent();
    }
}
