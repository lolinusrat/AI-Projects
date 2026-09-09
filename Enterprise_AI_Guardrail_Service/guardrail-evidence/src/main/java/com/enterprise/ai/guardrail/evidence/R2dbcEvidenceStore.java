package com.enterprise.ai.guardrail.evidence;

import com.enterprise.ai.guardrail.common.evidence.Evidence;
import com.enterprise.ai.guardrail.common.result.GuardrailResult;
import io.r2dbc.spi.Connection;
import io.r2dbc.spi.ConnectionFactory;
import io.r2dbc.spi.Statement;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Writes audit records to PostgreSQL over R2DBC.
 *
 * <h2>Three tables, one transaction</h2>
 *
 * <p>{@code guardrail_execution} holds one row per evaluation,
 * {@code guardrail_audit} one row per detector, {@code guardrail_evidence} one row
 * per finding. They are written in a single transaction because a decision row
 * without its evidence rows is worse than no row at all — it asserts that a
 * request was blocked and offers nothing to justify it, which is precisely the
 * shape of record that fails an audit.
 *
 * <p>The normalisation is what makes the store queryable in the ways it actually
 * gets queried: "how often did the secret scanner fire for this tenant last
 * quarter" is a straightforward aggregate over {@code guardrail_evidence}, and
 * would be a JSON scan if the findings were denormalised into the execution row.
 *
 * <h2>Raw SQL rather than an ORM</h2>
 *
 * <p>Deliberate. The write path is three parameterised inserts on the hot path of
 * every AI request in the enterprise, and the value of an entity mapper — change
 * tracking, lazy loading, identity — is nil for an append-only table nobody
 * updates. What is not nil is the cost of finding out that the mapper issued
 * <em>n</em> statements where one was intended.
 */
public class R2dbcEvidenceStore implements EvidenceStore {

    private static final Logger log = LoggerFactory.getLogger(R2dbcEvidenceStore.class);

    private static final String INSERT_EXECUTION = """
            INSERT INTO guardrail_execution (
                audit_id, request_id, trace_id, tenant, application, use_case, user_ref,
                session_id, phase, decision, severity, profile_id, policy_version, snapshot_id,
                prompt_version, model_profile, routing_policy, governed, degraded,
                duration_micros, evaluated_at, recorded_at)
            VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14,$15,$16,$17,$18,$19,$20,$21,$22)
            """;

    private static final String INSERT_AUDIT = """
            INSERT INTO guardrail_audit (
                audit_id, guardrail_id, check_name, decision, severity, confidence,
                status, message, duration_micros)
            VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9)
            """;

    private static final String INSERT_EVIDENCE = """
            INSERT INTO guardrail_evidence (
                evidence_id, audit_id, guardrail_id, rule_id, check_name, severity, confidence,
                span_field, span_start, span_end, matched_fingerprint, masked_excerpt,
                reason, retention, observed_at)
            VALUES ($1,$2,$3,$4,$5,$6,$7,$8,$9,$10,$11,$12,$13,$14,$15)
            """;

    private final ConnectionFactory connectionFactory;

    public R2dbcEvidenceStore(ConnectionFactory connectionFactory) {
        this.connectionFactory = connectionFactory;
    }

    @Override
    public Mono<Void> record(AuditRecord record) {
        return recordAll(List.of(record));
    }

    @Override
    public Mono<Void> recordAll(List<AuditRecord> records) {
        if (records == null || records.isEmpty()) {
            return Mono.empty();
        }
        return Mono.usingWhen(
                connectionFactory.create(),
                connection -> writeAll(connection, records),
                Connection::close,
                (connection, failure) -> Mono.from(connection.close()),
                Connection::close);
    }

    private Mono<Void> writeAll(Connection connection, List<AuditRecord> records) {
        return Mono.from(connection.beginTransaction())
                .thenMany(Flux.fromIterable(records)
                        .concatMap(record -> writeOne(connection, record)))
                .then(Mono.from(connection.commitTransaction()))
                .onErrorResume(failure -> Mono.from(connection.rollbackTransaction())
                        .then(Mono.error(failure)))
                .then();
    }

    private Mono<Void> writeOne(Connection connection, AuditRecord record) {
        return executionInsert(connection, record)
                .then(auditInserts(connection, record))
                .then(evidenceInserts(connection, record));
    }

    private Mono<Void> executionInsert(Connection connection, AuditRecord record) {
        var identity = record.identity();
        var evaluation = record.evaluation();
        var coordinates = evaluation.coordinates();

        Statement statement = connection.createStatement(INSERT_EXECUTION)
                .bind("$1", record.auditId())
                .bind("$2", identity.requestId());
        bindNullable(statement, "$3", identity.traceId());
        bindNullable(statement, "$4", identity.tenant());
        bindNullable(statement, "$5", identity.application());
        bindNullable(statement, "$6", identity.useCase());
        bindNullable(statement, "$7", identity.user());
        bindNullable(statement, "$8", identity.sessionId());
        statement.bind("$9", evaluation.phase().name())
                .bind("$10", evaluation.decision().name())
                .bind("$11", evaluation.severity().name());
        bindNullable(statement, "$12", coordinates == null ? null : coordinates.profileId());
        bindNullable(statement, "$13", coordinates == null ? null : coordinates.policyVersion());
        bindNullable(statement, "$14", coordinates == null ? null : coordinates.snapshotId());
        bindNullable(statement, "$15", coordinates == null ? null : coordinates.promptVersion());
        bindNullable(statement, "$16", coordinates == null ? null : coordinates.modelProfile());
        bindNullable(statement, "$17", coordinates == null ? null : coordinates.routingPolicy());
        statement.bind("$18", coordinates != null && coordinates.isGoverned())
                .bind("$19", evaluation.degraded())
                .bind("$20", evaluation.duration().toNanos() / 1_000L)
                .bind("$21", utc(evaluation.evaluatedAt()))
                .bind("$22", utc(record.recordedAt()));

        return Mono.from(statement.execute()).then();
    }

    private Mono<Void> auditInserts(Connection connection, AuditRecord record) {
        List<GuardrailResult> results = record.evaluation().results();
        if (results.isEmpty()) {
            return Mono.empty();
        }
        Statement statement = connection.createStatement(INSERT_AUDIT);
        for (int index = 0; index < results.size(); index++) {
            if (index > 0) {
                statement.add();
            }
            GuardrailResult result = results.get(index);
            statement.bind("$1", record.auditId())
                    .bind("$2", result.guardrailId())
                    .bind("$3", result.check().name())
                    .bind("$4", result.decision().name())
                    .bind("$5", result.severity().name())
                    .bind("$6", result.confidence())
                    .bind("$7", result.status().name());
            bindNullable(statement, "$8", result.message());
            statement.bind("$9", result.duration().toNanos() / 1_000L);
        }
        return Flux.from(statement.execute()).then();
    }

    private Mono<Void> evidenceInserts(Connection connection, AuditRecord record) {
        List<Evidence> evidence = record.evaluation().evidence();
        if (evidence.isEmpty()) {
            return Mono.empty();
        }
        Statement statement = connection.createStatement(INSERT_EVIDENCE);
        for (int index = 0; index < evidence.size(); index++) {
            if (index > 0) {
                statement.add();
            }
            Evidence item = evidence.get(index);
            statement.bind("$1", UUID.randomUUID())
                    .bind("$2", record.auditId())
                    .bind("$3", item.guardrailId())
                    .bind("$4", item.ruleId())
                    .bind("$5", item.check().name())
                    .bind("$6", item.severity().name())
                    .bind("$7", item.confidence());
            bindNullable(statement, "$8", item.span() == null ? null : item.span().field());
            statement.bind("$9", item.span() == null ? -1 : item.span().start())
                    .bind("$10", item.span() == null ? -1 : item.span().end());
            bindNullable(statement, "$11", item.matchedFingerprint());
            bindNullable(statement, "$12", item.maskedExcerpt());
            bindNullable(statement, "$13", item.reason());
            statement.bind("$14", item.retention().name())
                    .bind("$15", utc(item.observedAt()));
        }
        return Flux.from(statement.execute()).then();
    }

    /**
     * Binds a value that may be null.
     *
     * <p>R2DBC's {@code bind} rejects null outright and requires {@code bindNull}
     * with the target type — an easy thing to get wrong once per column, and the
     * failure is a runtime exception in the audit write path, which is the last
     * place anybody wants to discover a binding bug.
     */
    private void bindNullable(Statement statement, String parameter, String value) {
        if (value == null) {
            statement.bindNull(parameter, String.class);
        } else {
            statement.bind(parameter, value);
        }
    }

    /**
     * Converts to a naive UTC timestamp.
     *
     * <p>The columns are {@code timestamp} rather than {@code timestamptz}, so
     * everything is normalised to UTC on the way in. Storing local times in an
     * audit trail spanning regions makes ordering ambiguous twice a year, which is
     * not a property an audit trail may have.
     */
    private LocalDateTime utc(java.time.Instant instant) {
        return LocalDateTime.ofInstant(instant, ZoneOffset.UTC);
    }
}
