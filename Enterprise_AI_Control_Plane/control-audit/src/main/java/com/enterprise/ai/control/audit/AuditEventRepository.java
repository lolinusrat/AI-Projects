package com.enterprise.ai.control.audit;

import com.enterprise.ai.control.audit.entity.AuditEventEntity;
import com.enterprise.ai.control.common.audit.AuditAction;
import com.enterprise.ai.control.common.identity.ConfigurationKind;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Reads and appends audit rows.
 *
 * <p>Extends {@link JpaRepository} for the inherited {@code save}, and every
 * query below is a read. The inherited {@code delete} methods are the one wart:
 * they exist because Spring Data puts them there. The deployment guide revokes
 * {@code DELETE} on this table from the application's database role, which is
 * the enforcement that actually holds — an application-level convention would
 * not survive the first person who needs to clean up test data.
 */
public interface AuditEventRepository extends JpaRepository<AuditEventEntity, UUID> {

    /**
     * The history of one object, newest first.
     *
     * <p>The query an investigation starts from: everything that ever happened to
     * {@code prompts/customer-summary}, in one page, across every version.
     */
    Page<AuditEventEntity> findByKindAndObjectIdOrderByOccurredAtDesc(
            ConfigurationKind kind, String objectId, Pageable pageable);

    /** Everything one person did, newest first. */
    Page<AuditEventEntity> findByActorSubjectOrderByOccurredAtDesc(String actorSubject,
                                                                  Pageable pageable);

    /** Everything that happened under one request. */
    List<AuditEventEntity> findByCorrelationIdOrderByOccurredAtAsc(String correlationId);

    /**
     * A filtered search, with every filter optional.
     *
     * <p>Written as one query with null guards rather than as a Specification.
     * The filter set is fixed and small; a criteria builder would be more code to
     * express the same six predicates, and harder to read when someone is trying
     * to work out why a compliance report came back empty.
     */
    @Query("""
            select e from AuditEventEntity e
            where (:kind is null or e.kind = :kind)
              and (:objectId is null or e.objectId = :objectId)
              and (:actorSubject is null or e.actorSubject = :actorSubject)
              and (:action is null or e.action = :action)
              and (:from is null or e.occurredAt >= :from)
              and (:to is null or e.occurredAt < :to)
            order by e.occurredAt desc
            """)
    Page<AuditEventEntity> search(@Param("kind") ConfigurationKind kind,
                                  @Param("objectId") String objectId,
                                  @Param("actorSubject") String actorSubject,
                                  @Param("action") AuditAction action,
                                  @Param("from") Instant from,
                                  @Param("to") Instant to,
                                  Pageable pageable);
}
