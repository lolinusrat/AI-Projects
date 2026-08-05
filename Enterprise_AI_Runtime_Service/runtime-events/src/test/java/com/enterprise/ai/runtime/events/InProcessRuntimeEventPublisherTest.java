package com.enterprise.ai.runtime.events;

import static org.assertj.core.api.Assertions.assertThat;

import com.enterprise.ai.runtime.common.spi.RuntimeEventPublisher;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import reactor.test.StepVerifier;

class InProcessRuntimeEventPublisherTest {

    private static RuntimeEventPublisher.RuntimeEvent event(String type) {
        return new RuntimeEventPublisher.RuntimeEvent(type, "req-1", "acme", Instant.now(),
                Map.of("application", "retail-dashboard"));
    }

    @Test
    void deliversToSubscribers() {
        InProcessRuntimeEventPublisher publisher = new InProcessRuntimeEventPublisher(16);

        StepVerifier.create(publisher.events().take(1))
                .then(() -> publisher.publish(
                        event(RuntimeEventPublisher.RuntimeEvent.REQUEST_COMPLETED)).subscribe())
                .assertNext(received -> assertThat(received.requestId()).isEqualTo("req-1"))
                .verifyComplete();
    }

    @Test
    @DisplayName("publishing with no subscriber succeeds: telemetry must never fail a request")
    void succeedsWithNoSubscribers() {
        StepVerifier.create(new InProcessRuntimeEventPublisher(16)
                        .publish(event(RuntimeEventPublisher.RuntimeEvent.REQUEST_FAILED)))
                .verifyComplete();
    }

    @Test
    @DisplayName("a full buffer drops events rather than failing the request that produced them")
    void dropsWhenBufferIsFull() {
        // Buffering unboundedly would turn a slow consumer into an out-of-memory
        // error in the service handling customer traffic. Events are telemetry;
        // the usage ledger is the durable record.
        InProcessRuntimeEventPublisher publisher = new InProcessRuntimeEventPublisher(1);

        for (int i = 0; i < 100; i++) {
            StepVerifier.create(publisher.publish(
                    event(RuntimeEventPublisher.RuntimeEvent.REQUEST_COMPLETED))).verifyComplete();
        }
    }

    @Test
    @DisplayName("an event with no timestamp is stamped rather than left null")
    void defaultsOccurredAt() {
        RuntimeEventPublisher.RuntimeEvent stamped = new RuntimeEventPublisher.RuntimeEvent(
                "runtime.test", "req-1", "acme", null, Map.of());

        assertThat(stamped.occurredAt()).isNotNull();
        assertThat(stamped.attributes()).isEmpty();
    }
}
