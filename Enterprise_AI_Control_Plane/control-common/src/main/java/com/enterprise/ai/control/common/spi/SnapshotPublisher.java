package com.enterprise.ai.control.common.spi;

import com.enterprise.ai.control.common.wire.RuntimeSnapshot;

/**
 * One way of getting a snapshot to the execution plane.
 *
 * <p>Pluggable because organisations differ in what they already run, not
 * because the abstraction is interesting. Kafka where there is a broker; Redis
 * where the runtime already reads a shared cache; a REST push where the fleet is
 * small and reachable; a file where the deployment is air-gapped and a snapshot
 * arrives by pipeline. All four distribute the same immutable document, so
 * adding one never changes what is published — only how it travels.
 *
 * <p>Implementations receive the pre-serialized {@code document} alongside the
 * snapshot. Serializing once, canonically, at assembly time is what makes the
 * checksum meaningful: two publishers must not distribute byte-different
 * renderings of the same version.
 */
public interface SnapshotPublisher {

    /** Name used in configuration, metrics and the publication record. */
    String name();

    /**
     * Distributes a snapshot.
     *
     * @param snapshot the assembled configuration
     * @param document its canonical serialization, already checksummed
     * @throws com.enterprise.ai.control.common.exception.PublicationException on failure
     */
    void publish(RuntimeSnapshot snapshot, String document);

    /**
     * Whether this publisher is currently able to accept a publication.
     *
     * <p>Consulted before a publication is attempted so that an unreachable
     * target is reported as a target that was skipped, rather than as a
     * publication that half-succeeded.
     */
    default boolean isAvailable() {
        return true;
    }
}
