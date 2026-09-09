package com.enterprise.ai.control.registry;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.lifecycle.LifecycleState;
import com.enterprise.ai.control.registry.entity.ConfigurationVersionEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Immutable versions, indexed by their natural key and by lifecycle state. */
public interface ConfigurationVersionRepository
        extends JpaRepository<ConfigurationVersionEntity, UUID> {

    /**
     * Every version of an object, newest first.
     *
     * <p>Ordered by the three integer components, not the label. {@code "1.10.0"}
     * sorts before {@code "1.9.0"} as a string, which would make "the latest
     * version" wrong from version ten onward — late enough that nobody connects
     * the bug to the sort.
     */
    @Query("""
            select v from ConfigurationVersionEntity v
            where v.kind = :kind and v.objectId = :objectId
            order by v.versionMajor desc, v.versionMinor desc, v.versionPatch desc
            """)
    List<ConfigurationVersionEntity> findAllVersions(@Param("kind") ConfigurationKind kind,
                                                     @Param("objectId") String objectId);

    @Query("""
            select v from ConfigurationVersionEntity v
            where v.kind = :kind and v.objectId = :objectId
              and v.versionMajor = :major and v.versionMinor = :minor and v.versionPatch = :patch
            """)
    Optional<ConfigurationVersionEntity> findVersion(@Param("kind") ConfigurationKind kind,
                                                     @Param("objectId") String objectId,
                                                     @Param("major") int major,
                                                     @Param("minor") int minor,
                                                     @Param("patch") int patch);

    /** Every version of a kind in one state. The assembler's primary read. */
    List<ConfigurationVersionEntity> findByKindAndState(ConfigurationKind kind, LifecycleState state);

    /**
     * Every version of a kind in any of several states.
     *
     * <p>Serves the assembler's prompt read, which needs published and deprecated
     * versions together so a caller pinning an older version still resolves.
     */
    List<ConfigurationVersionEntity> findByKindAndStateIn(ConfigurationKind kind,
                                                          Collection<LifecycleState> states);

    /** Every version of one object in one state. */
    List<ConfigurationVersionEntity> findByKindAndObjectIdAndState(ConfigurationKind kind,
                                                                   String objectId,
                                                                   LifecycleState state);

    /** Versions awaiting a reviewer, across every registry — the review queue. */
    List<ConfigurationVersionEntity> findByStateOrderByCreatedAtAsc(LifecycleState state);

    long countByKindAndState(ConfigurationKind kind, LifecycleState state);

    long countByState(LifecycleState state);

    /**
     * Whether an identical specification is already recorded for this object.
     *
     * <p>Lets the registry refuse a new version that changes nothing. Without it,
     * a pipeline that submits its configuration on every run mints a version per
     * deployment, and the history that should show four real changes over a year
     * shows four hundred.
     */
    boolean existsByKindAndObjectIdAndSpecChecksum(ConfigurationKind kind, String objectId,
                                                    String specChecksum);
}
