package com.enterprise.ai.guardrail.evidence;

import java.util.List;
import reactor.core.publisher.Mono;

/**
 * Where audit records go.
 *
 * <p>A port, so that the storage decision is a deployment decision. The shipped
 * implementation writes to PostgreSQL, which suits an enterprise that wants to
 * query its guardrail history with SQL; an organisation that would rather stream
 * everything into its SIEM implements this instead, and nothing above it changes.
 */
public interface EvidenceStore {

    /** Persists one record. Completes when it is durable. */
    Mono<Void> record(AuditRecord record);

    /**
     * Persists a batch.
     *
     * <p>Separate from calling {@link #record} in a loop because the difference is
     * an order of magnitude: one multi-row insert against one connection, versus
     * <em>n</em> round-trips each taking a connection from a pool sized for the
     * request path. At this service's write volume — one to two rows per AI request
     * in the enterprise — that distinction decides whether the audit trail is a
     * background cost or the bottleneck.
     */
    Mono<Void> recordAll(List<AuditRecord> records);

    /**
     * A store that discards everything, for tests only.
     *
     * <p>Never wired in a deployment: {@code guardrail.evidence.required} defaults
     * to true and startup fails if audit is not configured. Audit is not optional,
     * and a no-op store in production would make every decision undefendable while
     * everything looked healthy.
     */
    final class Discarding implements EvidenceStore {

        @Override
        public Mono<Void> record(AuditRecord record) {
            return Mono.empty();
        }

        @Override
        public Mono<Void> recordAll(List<AuditRecord> records) {
            return Mono.empty();
        }
    }
}
