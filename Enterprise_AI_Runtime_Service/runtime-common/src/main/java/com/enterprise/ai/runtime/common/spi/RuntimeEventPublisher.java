package com.enterprise.ai.runtime.common.spi;

import java.time.Instant;
import java.util.Map;
import reactor.core.publisher.Mono;

/**
 * Publishes runtime events for anything downstream that wants them.
 *
 * <p>The seam a Kafka producer slots into later without the emitting code
 * changing. The default implementation publishes in-process, which is enough for
 * a single deployment and keeps a broker out of the local development stack.
 *
 * <p>Publication is fire-and-forget by contract. An event bus that can fail a
 * customer's request is a liability, and treating "the analytics pipeline is
 * down" as a reason to refuse traffic is how a nice-to-have becomes a Sev 1.
 */
@FunctionalInterface
public interface RuntimeEventPublisher {

    /**
     * @param event the event to publish
     * @return completes when the event has been handed off, never with an error
     */
    Mono<Void> publish(RuntimeEvent event);

    /**
     * One thing that happened.
     *
     * @param type       event type, e.g. {@code runtime.request.completed}
     * @param requestId  the request it belongs to
     * @param tenant     tenant it is attributed to
     * @param occurredAt when it happened
     * @param attributes payload, flat and JSON-renderable
     */
    record RuntimeEvent(
            String type,
            String requestId,
            String tenant,
            Instant occurredAt,
            Map<String, Object> attributes) {

        public RuntimeEvent {
            occurredAt = occurredAt == null ? Instant.now() : occurredAt;
            attributes = attributes == null ? Map.of() : Map.copyOf(attributes);
        }

        public static final String REQUEST_COMPLETED = "runtime.request.completed";
        public static final String REQUEST_FAILED = "runtime.request.failed";
        public static final String GUARDRAIL_VIOLATED = "runtime.guardrail.violated";
        public static final String BUDGET_EXCEEDED = "runtime.budget.exceeded";
        public static final String APPROVAL_REQUESTED = "runtime.approval.requested";
        public static final String EVALUATION_COMPLETED = "runtime.evaluation.completed";
    }
}
