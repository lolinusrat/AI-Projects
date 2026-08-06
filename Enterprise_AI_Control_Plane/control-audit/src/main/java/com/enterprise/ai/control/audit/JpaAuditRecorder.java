package com.enterprise.ai.control.audit;

import com.enterprise.ai.control.audit.entity.AuditEventEntity;
import com.enterprise.ai.control.common.audit.AuditEvent;
import com.enterprise.ai.control.common.spi.AuditRecorder;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * Writes audit rows in the caller's transaction.
 *
 * <p>{@link Propagation#MANDATORY} rather than {@code REQUIRED}, and that is the
 * whole point of this class. {@code REQUIRED} would quietly open a transaction
 * of its own when a caller forgot to start one, and the audit row would then
 * commit independently of the change it describes — producing records for
 * changes that rolled back, and worse, no record for a change that committed
 * after an audit failure. {@code MANDATORY} turns "someone called this outside a
 * transaction" into an immediate, loud failure at development time.
 */
public class JpaAuditRecorder implements AuditRecorder {

    private static final Logger log = LoggerFactory.getLogger(JpaAuditRecorder.class);

    private static final TypeReference<Map<String, String>> ATTRIBUTE_MAP = new TypeReference<>() {
    };

    private final AuditEventRepository repository;
    private final ObjectMapper objectMapper;

    public JpaAuditRecorder(AuditEventRepository repository, ObjectMapper objectMapper) {
        this.repository = repository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(propagation = Propagation.MANDATORY)
    public void record(AuditEvent event) {
        repository.save(AuditEventEntity.from(event, serialize(event.attributes())));
        log.debug("audit: {} {} {} by {} correlation={}", event.action(), event.kind(),
                event.objectId(), event.actorSubject(), event.correlationId());
    }

    /** Parses a stored attribute document, tolerating one that cannot be read. */
    Map<String, String> deserialize(String document) {
        if (document == null || document.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(document, ATTRIBUTE_MAP);
        } catch (Exception e) {
            // A record with unreadable attributes is still evidence of who did
            // what and when. Failing the whole query over the least important
            // column would hide the rest of the trail from the person reading it.
            log.warn("audit attributes could not be parsed; returning the record without them", e);
            return Map.of();
        }
    }

    private String serialize(Map<String, String> attributes) {
        if (attributes == null || attributes.isEmpty()) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(attributes);
        } catch (Exception e) {
            // Never fail the audited operation over its own metadata.
            log.warn("audit attributes could not be serialized; recording without them", e);
            return null;
        }
    }
}
