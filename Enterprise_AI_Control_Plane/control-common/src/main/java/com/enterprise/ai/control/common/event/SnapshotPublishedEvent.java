package com.enterprise.ai.control.common.event;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * A runtime configuration snapshot reached its consumers.
 *
 * <p>The event the rest of the platform actually waits on. It names the version
 * so an operator can correlate a change in runtime behaviour with the
 * publication that caused it, and carries the checksum so a consumer can tell a
 * genuine republication from a redelivery of one it already applied.
 *
 * @param eventId          unique id for deduplication
 * @param occurredAt       when publication completed
 * @param actor            subject that published
 * @param correlationId    ties this to the publish request
 * @param snapshotVersion  the published version
 * @param environment      the environment it applies to
 * @param checksum         SHA-256 of the canonical snapshot document
 * @param previousVersion  what it replaced, absent for a first publication
 * @param objectCount      governed objects in the snapshot
 * @param publishedTargets names of the publishers that accepted it
 * @param rollback         whether this publication restored an earlier snapshot
 */
public record SnapshotPublishedEvent(
        UUID eventId,
        Instant occurredAt,
        String actor,
        String correlationId,
        String snapshotVersion,
        String environment,
        String checksum,
        String previousVersion,
        int objectCount,
        List<String> publishedTargets,
        boolean rollback) implements ControlPlaneEvent {

    public SnapshotPublishedEvent {
        publishedTargets = publishedTargets == null ? List.of() : List.copyOf(publishedTargets);
    }

    /** {@code RuntimeConfigurationPublished}, or {@code RuntimeConfigurationRolledBack}. */
    @Override
    public String type() {
        return rollback ? "RuntimeConfigurationRolledBack" : "RuntimeConfigurationPublished";
    }
}
