package com.enterprise.ai.guardrail.common.policy;

import java.time.Instant;
import java.util.Objects;

/**
 * Exactly which published policy a decision was made under.
 *
 * <p>Recorded on every audit row, and the reason the audit trail is worth
 * keeping. Six months after the fact, "the request was blocked" is not a
 * defensible answer to a regulator; "the request was blocked under
 * guardrail-policy {@code customer-support} version {@code 4.2.0}, published in
 * snapshot {@code 2026-03-11T09:14:22Z/sn-8831}, whose approval record names two
 * approvers" is. That chain only exists if the executing service writes down the
 * version it executed, at the moment it executed it.
 *
 * <p>Which is also why this is not just a profile name. The profile name is
 * stable while its contents change underneath; the version and snapshot are what
 * make the decision reproducible.
 *
 * @param profileId      the guardrail profile the Runtime Service named
 * @param policyVersion  the semantic version of the published guardrail policy
 * @param snapshotId     the Control Plane runtime-configuration snapshot it came from
 * @param publishedAt    when the Control Plane published that snapshot
 * @param promptVersion  the prompt version in play, when the Runtime Service reported one
 * @param modelProfile   the model profile in play
 * @param routingPolicy  the routing policy in play
 */
public record PolicyCoordinates(
        String profileId,
        String policyVersion,
        String snapshotId,
        Instant publishedAt,
        String promptVersion,
        String modelProfile,
        String routingPolicy) {

    public PolicyCoordinates {
        Objects.requireNonNull(profileId, "profileId");
        policyVersion = policyVersion == null ? "unversioned" : policyVersion;
    }

    /**
     * Coordinates for a locally-defined profile with no Control Plane behind it.
     *
     * <p>Used by tests and by the bootstrap profile. {@code snapshotId} is left
     * null so that an audit reader can tell at a glance that this decision was
     * not made under governed configuration.
     */
    public static PolicyCoordinates local(String profileId, String policyVersion) {
        return new PolicyCoordinates(profileId, policyVersion, null, null, null, null, null);
    }

    /** Whether these coordinates trace back to a published Control Plane snapshot. */
    public boolean isGoverned() {
        return snapshotId != null && !snapshotId.isBlank();
    }

    /** A compact identifier for metric tags and log lines. */
    public String shortForm() {
        return profileId + "@" + policyVersion;
    }

    /** These coordinates with the Runtime Service's execution references filled in. */
    public PolicyCoordinates withExecutionReferences(String prompt, String model, String routing) {
        return new PolicyCoordinates(profileId, policyVersion, snapshotId, publishedAt,
                prompt, model, routing);
    }
}
