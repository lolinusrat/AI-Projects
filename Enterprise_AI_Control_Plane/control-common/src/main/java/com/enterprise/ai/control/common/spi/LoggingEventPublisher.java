package com.enterprise.ai.control.common.spi;

import com.enterprise.ai.control.common.event.ControlPlaneEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The fallback event publisher: writes the event to the log and returns.
 *
 * <p>Selected when no broker is configured, which is the normal state on a
 * developer's machine and in most tests. It is a real implementation rather than
 * a no-op so that a deployment which never wires Kafka still leaves a trace of
 * what the plane announced — and so that "events are not reaching the consumer"
 * can be diagnosed by reading one log rather than by guessing whether the
 * publisher was ever called.
 */
public class LoggingEventPublisher implements ControlPlaneEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(LoggingEventPublisher.class);

    @Override
    public void publish(ControlPlaneEvent event) {
        log.info("event {} id={} actor={} correlation={}", event.type(), event.eventId(),
                event.actor(), event.correlationId());
    }
}
