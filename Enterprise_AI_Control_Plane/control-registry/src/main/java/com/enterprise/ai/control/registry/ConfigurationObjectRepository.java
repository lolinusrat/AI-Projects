package com.enterprise.ai.control.registry;

import com.enterprise.ai.control.registry.entity.ConfigurationObjectEntity;
import com.enterprise.ai.control.common.identity.ConfigurationKind;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/** Registry entries, keyed by {@code kind:objectId}. */
public interface ConfigurationObjectRepository
        extends JpaRepository<ConfigurationObjectEntity, String> {

    List<ConfigurationObjectEntity> findByKindOrderByObjectIdAsc(ConfigurationKind kind);

    Page<ConfigurationObjectEntity> findByKind(ConfigurationKind kind, Pageable pageable);

    Page<ConfigurationObjectEntity> findByKindAndOwner(ConfigurationKind kind, String owner,
                                                       Pageable pageable);

    /**
     * Objects of a kind that have something published.
     *
     * <p>{@code currentMajor} is null until an object's first publication, so its
     * presence is the cheapest possible test for "is this live" — no join to the
     * version table, and no scan of states.
     */
    List<ConfigurationObjectEntity> findByKindAndCurrentMajorIsNotNull(ConfigurationKind kind);

    long countByKind(ConfigurationKind kind);
}
