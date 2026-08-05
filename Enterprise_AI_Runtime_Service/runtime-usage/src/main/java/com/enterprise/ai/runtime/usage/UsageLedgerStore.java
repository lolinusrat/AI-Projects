package com.enterprise.ai.runtime.usage;

import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/**
 * Where usage rows are durably written.
 *
 * <p>A port, because the durable store is a deployment decision — PostgreSQL for
 * a single region, a warehouse sink for an organisation that already has one, or
 * a Kafka topic feeding both. The pipeline writes the same row regardless.
 */
public interface UsageLedgerStore {

    /**
     * Appends a row.
     *
     * @param record the completed request
     * @return completes when written
     */
    Mono<Void> append(UsageRecord record);

    /**
     * Reads recent rows for a tenant.
     *
     * <p>Present for operational inspection — answering "what did this tenant run
     * in the last hour" during an incident, without going to the warehouse. It is
     * not a reporting API; chargeback reads from the durable store directly.
     *
     * @param tenant the tenant
     * @param limit  maximum rows
     */
    Flux<UsageRecord> recent(String tenant, int limit);
}
