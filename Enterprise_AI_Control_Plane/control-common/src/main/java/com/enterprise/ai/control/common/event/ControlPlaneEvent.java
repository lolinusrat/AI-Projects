package com.enterprise.ai.control.common.event;

import java.time.Instant;
import java.util.UUID;

/**
 * Something the plane did that other systems may care about.
 *
 * <p>Events are notifications, never the source of truth. A consumer that missed
 * {@code PromptPublished} can read the current snapshot and be correct; a
 * consumer that replayed every event and rebuilt state from them would be
 * betting that this plane never loses one. The database is authoritative, the
 * stream is a convenience, and keeping that asymmetry explicit is what allows
 * the event publisher to be best-effort without weakening any guarantee.
 *
 * @see ConfigurationLifecycleEvent
 * @see SnapshotPublishedEvent
 */
public sealed interface ControlPlaneEvent
        permits ConfigurationLifecycleEvent, SnapshotPublishedEvent {

    /** Unique id, so a consumer can deduplicate a redelivery. */
    UUID eventId();

    /** When the thing happened — not when the event was delivered. */
    Instant occurredAt();

    /** Subject responsible, or {@code system}. */
    String actor();

    /**
     * Ties this event to the request that caused it.
     *
     * <p>One API call can produce several events — publishing a snapshot
     * deprecates versions, promotes others and emits a publication event. Without
     * a shared correlation id those arrive at a consumer as unrelated facts, and
     * the operator reading them has no way to reconstruct the one action that
     * produced them.
     */
    String correlationId();

    /**
     * The wire name of this event, e.g. {@code PromptApproved}.
     *
     * <p>Composed rather than declared, so the platform's event vocabulary stays
     * consistent as registries are added. A consumer routing on the string sees
     * exactly the names the architecture specifies.
     */
    String type();

    /** Converts an enum-shaped name to the PascalCase used on the wire. */
    static String pascalCase(String screamingSnake) {
        StringBuilder out = new StringBuilder(screamingSnake.length());
        for (String word : screamingSnake.split("_")) {
            if (word.isEmpty()) {
                continue;
            }
            out.append(Character.toUpperCase(word.charAt(0)))
                    .append(word.substring(1).toLowerCase(java.util.Locale.ROOT));
        }
        return out.toString();
    }
}
