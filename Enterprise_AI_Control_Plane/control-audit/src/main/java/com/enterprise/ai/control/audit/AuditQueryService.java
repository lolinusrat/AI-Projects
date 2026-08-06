package com.enterprise.ai.control.audit;

import com.enterprise.ai.control.common.audit.AuditAction;
import com.enterprise.ai.control.common.audit.AuditEvent;
import com.enterprise.ai.control.common.identity.ConfigurationKind;
import java.time.Instant;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.transaction.annotation.Transactional;

/**
 * Reads the audit trail.
 *
 * <p>Separate from {@link JpaAuditRecorder} because reading and writing an audit
 * log are different operations with different callers and different risks. The
 * recorder is used by every governance service and must be transactional and
 * cheap; this is used by auditors and reports, is read-only, and is the one that
 * gets given a wide date range on a large table.
 */
public class AuditQueryService {

    /**
     * Ceiling on a single page.
     *
     * <p>An unbounded page over a table that grows forever is the query that
     * takes the plane down at the least convenient moment — during the
     * investigation that needed it.
     */
    private static final int MAX_PAGE_SIZE = 500;

    private final AuditEventRepository repository;
    private final JpaAuditRecorder recorder;

    public AuditQueryService(AuditEventRepository repository, JpaAuditRecorder recorder) {
        this.repository = repository;
        this.recorder = recorder;
    }

    /** A filtered, paged search. Every filter is optional. */
    @Transactional(readOnly = true)
    public Page<AuditEvent> search(ConfigurationKind kind, String objectId, String actorSubject,
                                   AuditAction action, Instant from, Instant to, Pageable pageable) {
        return repository.search(kind, blankToNull(objectId), blankToNull(actorSubject), action,
                        from, to, capped(pageable))
                .map(entity -> entity.toDomain(recorder.deserialize(entity.getAttributes())));
    }

    /** The full history of one object, newest first. */
    @Transactional(readOnly = true)
    public Page<AuditEvent> historyOf(ConfigurationKind kind, String objectId, Pageable pageable) {
        return repository.findByKindAndObjectIdOrderByOccurredAtDesc(kind, objectId, capped(pageable))
                .map(entity -> entity.toDomain(recorder.deserialize(entity.getAttributes())));
    }

    /**
     * Everything that happened under one request, oldest first.
     *
     * <p>Oldest first here and newest first everywhere else, deliberately. The
     * other queries answer "what happened recently"; this one reconstructs a
     * single action's sequence, which only reads correctly forwards.
     */
    @Transactional(readOnly = true)
    public List<AuditEvent> byCorrelation(String correlationId) {
        return repository.findByCorrelationIdOrderByOccurredAtAsc(correlationId).stream()
                .map(entity -> entity.toDomain(recorder.deserialize(entity.getAttributes())))
                .toList();
    }

    private static Pageable capped(Pageable requested) {
        if (requested == null) {
            return PageRequest.of(0, 50);
        }
        return requested.getPageSize() > MAX_PAGE_SIZE
                ? PageRequest.of(requested.getPageNumber(), MAX_PAGE_SIZE, requested.getSort())
                : requested;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }
}
