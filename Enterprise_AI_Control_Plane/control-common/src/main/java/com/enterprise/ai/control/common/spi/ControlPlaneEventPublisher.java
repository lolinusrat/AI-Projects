package com.enterprise.ai.control.common.spi;

import com.enterprise.ai.control.common.event.ControlPlaneEvent;

/**
 * Announces what the plane did.
 *
 * <p>Best-effort by contract. An implementation that cannot reach its broker must
 * log and return, never propagate: a Kafka outage must not prevent a prompt from
 * being approved, because the approval is the durable fact and the event is only
 * the notification of it. Callers must not treat a successful publish as part of
 * their success condition.
 */
public interface ControlPlaneEventPublisher {

    /** Publishes one event, swallowing transport failures. */
    void publish(ControlPlaneEvent event);
}
