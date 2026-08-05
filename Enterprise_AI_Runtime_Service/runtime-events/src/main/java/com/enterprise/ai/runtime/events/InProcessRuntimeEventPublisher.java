package com.enterprise.ai.runtime.events;

import com.enterprise.ai.runtime.common.spi.RuntimeEventPublisher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.publisher.Sinks;

/**
 * Publishes runtime events in-process.
 *
 * <p>The default, and the seam a Kafka producer replaces without any emitting
 * code changing. Keeping a broker out of the default configuration means the
 * service runs on a laptop with nothing else installed, which is worth more than
 * it sounds: the alternative is that everyone's first hour with the codebase is
 * spent on infrastructure.
 *
 * <p>The sink drops events when no subscriber is keeping up, and that is the
 * correct behaviour rather than a shortcut. The alternative — buffering
 * unboundedly — turns a slow consumer into an out-of-memory error in the service
 * that serves customer traffic. Events are telemetry; the usage ledger is the
 * durable record, and it is written separately and synchronously.
 */
public class InProcessRuntimeEventPublisher implements RuntimeEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(InProcessRuntimeEventPublisher.class);

    private final Sinks.Many<RuntimeEvent> sink;

    public InProcessRuntimeEventPublisher(int bufferSize) {
        // Multicast so several subscribers each see every event, with a bounded
        // buffer for late or slow ones.
        this.sink = Sinks.many().multicast().onBackpressureBuffer(bufferSize, false);
    }

    @Override
    public Mono<Void> publish(RuntimeEvent event) {
        return Mono.fromRunnable(() -> {
            Sinks.EmitResult result = sink.tryEmitNext(event);
            if (result.isFailure()) {
                // Debug, not warn. A dropped telemetry event during a burst is
                // expected behaviour; logging it at warning level would fill the
                // log with the noise it was meant to help someone find things in.
                log.debug("dropped runtime event {} for request {}: {}",
                        event.type(), event.requestId(), result);
            }
        });
    }

    /**
     * The event stream, for in-process subscribers.
     *
     * @return a hot flux; subscribers see events published after they subscribe
     */
    public Flux<RuntimeEvent> events() {
        return sink.asFlux();
    }
}
