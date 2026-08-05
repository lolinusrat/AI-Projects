package com.enterprise.ai.runtime.usage;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * A bounded ring of recent usage rows, held in memory.
 *
 * <p><strong>Not durable, and not a ledger.</strong> Rows are lost on restart,
 * which for the record chargeback settles against would be disqualifying. It
 * exists so the service runs and can be exercised end to end without a database,
 * and so the operational read path has something to return in a test.
 *
 * <p>A production deployment configures {@code R2dbcUsageLedgerStore} or points
 * the port at whatever the organisation already bills from. The bound here is
 * what keeps a forgotten misconfiguration from becoming a slow memory leak
 * instead of an obvious missing table.
 */
public class InMemoryUsageLedgerStore implements UsageLedgerStore {

    private final int capacity;
    private final Deque<UsageRecord> records;

    public InMemoryUsageLedgerStore(int capacity) {
        this.capacity = capacity;
        this.records = new ArrayDeque<>(capacity);
    }

    @Override
    public Mono<Void> append(UsageRecord record) {
        return Mono.fromRunnable(() -> {
            synchronized (records) {
                if (records.size() >= capacity) {
                    records.removeFirst();
                }
                records.addLast(record);
            }
        });
    }

    @Override
    public Flux<UsageRecord> recent(String tenant, int limit) {
        return Flux.defer(() -> {
            List<UsageRecord> snapshot;
            synchronized (records) {
                snapshot = new ArrayList<>(records);
            }
            List<UsageRecord> matching = snapshot.stream()
                    .filter(record -> tenant == null || tenant.equals(record.tenant()))
                    .toList();
            // Most recent first, which is what an operator looking at an incident
            // wants without having to scroll.
            List<UsageRecord> reversed = new ArrayList<>(matching);
            java.util.Collections.reverse(reversed);
            return Flux.fromIterable(reversed.subList(0, Math.min(limit, reversed.size())));
        });
    }

    /** Current row count, for tests and the health endpoint. */
    public int size() {
        synchronized (records) {
            return records.size();
        }
    }
}
