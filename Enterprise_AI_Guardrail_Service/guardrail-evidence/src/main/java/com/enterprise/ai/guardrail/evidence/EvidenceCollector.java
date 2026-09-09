package com.enterprise.ai.guardrail.evidence;

import com.enterprise.ai.guardrail.common.error.EvidenceCollectionException;
import com.enterprise.ai.guardrail.common.result.GuardrailEvaluation;
import com.enterprise.ai.guardrail.common.context.RequestIdentity;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.Disposable;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Scheduler;
import reactor.core.scheduler.Schedulers;

/**
 * Records every decision, without putting the database in the request path.
 *
 * <h2>The tension this class resolves</h2>
 *
 * <p>Two requirements pull against each other. Audit cannot be disabled, and a
 * decision this service cannot record is a decision it must not report as made.
 * But this service sits in front of every AI request in the enterprise, and a
 * synchronous database write per request adds latency to all of them and makes
 * the guardrail's availability a function of the audit database's.
 *
 * <p>The resolution is to split by what the record is worth:
 *
 * <ul>
 *   <li><strong>Enforcement actions</strong> — anything that blocked, redacted or
 *       escalated — are written <em>before</em> the decision is reported. These are
 *       the records somebody will ask about, and the write is on the path
 *       deliberately. If it fails, the request fails with
 *       {@link EvidenceCollectionException}: reporting a block whose justification
 *       was lost is worse than an error the caller can retry.
 *   <li><strong>Clean evaluations</strong> — the overwhelming majority — are
 *       buffered and written in batches. Losing a few in a crash costs an
 *       aggregate statistic, and nothing anybody will litigate.
 * </ul>
 *
 * <h2>Back pressure</h2>
 *
 * <p>The buffer is bounded, and when it fills the oldest entries are dropped with a
 * counter incremented. Growing without limit would turn an audit-database outage
 * into an out-of-memory in the service that guards every AI request — trading a
 * degraded audit trail for a total outage, which is the wrong way round. The drop
 * count is a metric with an alert on it, so the degradation is visible rather than
 * silent.
 */
public class EvidenceCollector {

    private static final Logger log = LoggerFactory.getLogger(EvidenceCollector.class);

    private final EvidenceStore store;
    private final int bufferCapacity;
    private final int batchSize;
    private final Duration flushInterval;
    private final Scheduler scheduler;

    private final ConcurrentLinkedQueue<AuditRecord> buffer = new ConcurrentLinkedQueue<>();
    private final AtomicInteger buffered = new AtomicInteger();
    private final AtomicInteger dropped = new AtomicInteger();
    private volatile Disposable flushTask;

    public EvidenceCollector(EvidenceStore store, int bufferCapacity, int batchSize,
                             Duration flushInterval) {
        this(store, bufferCapacity, batchSize, flushInterval, Schedulers.boundedElastic());
    }

    EvidenceCollector(EvidenceStore store, int bufferCapacity, int batchSize,
                      Duration flushInterval, Scheduler scheduler) {
        this.store = store;
        this.bufferCapacity = bufferCapacity;
        this.batchSize = batchSize;
        this.flushInterval = flushInterval;
        this.scheduler = scheduler;
    }

    /** Starts the periodic flush. Called by the configuration after construction. */
    public void start() {
        flushTask = Mono.defer(this::flush)
                .repeatWhen(completed -> completed.delayElements(flushInterval, scheduler))
                .subscribe(
                        ignored -> { },
                        failure -> log.error("evidence flush loop terminated: {}", failure.toString()));
    }

    /** Stops the periodic flush and drains what is buffered. */
    public void stop() {
        Disposable task = flushTask;
        if (task != null) {
            task.dispose();
        }
        flush().block(Duration.ofSeconds(10));
    }

    /**
     * Records an evaluation.
     *
     * <p>Completes when the record is durable, for an enforcement action, and
     * immediately for a clean one.
     */
    public Mono<Void> record(RequestIdentity identity, GuardrailEvaluation evaluation) {
        AuditRecord record = AuditRecord.of(identity, evaluation);

        if (record.requiresSynchronousWrite()) {
            return store.record(record)
                    .onErrorMap(failure -> new EvidenceCollectionException(
                            identity.requestId(), "the evidence store rejected the write", failure));
        }
        enqueue(record);
        return Mono.empty();
    }

    private void enqueue(AuditRecord record) {
        buffer.add(record);
        int size = buffered.incrementAndGet();

        while (size > bufferCapacity) {
            AuditRecord evicted = buffer.poll();
            if (evicted == null) {
                break;
            }
            size = buffered.decrementAndGet();
            int total = dropped.incrementAndGet();
            if (total % 1000 == 1) {
                log.error("evidence buffer is full at {} records; dropped {} clean-evaluation "
                                + "records so far. The audit store is not keeping up.",
                        bufferCapacity, total);
            }
        }
        if (size >= batchSize) {
            flush().subscribe(
                    ignored -> { },
                    failure -> log.warn("evidence batch flush failed: {}", failure.toString()));
        }
    }

    /**
     * Writes what is buffered.
     *
     * <p>Records are re-queued on failure so that a transient database blip does
     * not lose them — but only up to capacity, and the eviction above still
     * applies. Retrying forever into a store that is genuinely down is how the
     * buffer becomes a memory leak with extra steps.
     */
    public Mono<Void> flush() {
        List<AuditRecord> batch = new ArrayList<>(batchSize);
        for (int taken = 0; taken < batchSize; taken++) {
            AuditRecord record = buffer.poll();
            if (record == null) {
                break;
            }
            buffered.decrementAndGet();
            batch.add(record);
        }
        if (batch.isEmpty()) {
            return Mono.empty();
        }
        return store.recordAll(batch)
                .doOnError(failure -> {
                    log.warn("could not write {} buffered evidence records, re-queueing: {}",
                            batch.size(), failure.toString());
                    batch.forEach(this::enqueue);
                })
                .onErrorResume(failure -> Mono.empty());
    }

    /** Records dropped because the buffer was full. A metric with an alert on it. */
    public int droppedCount() {
        return dropped.get();
    }

    /** Records waiting to be written. */
    public int bufferedCount() {
        return buffered.get();
    }
}
