package com.enterprise.ai.control.common.domain;

import com.enterprise.ai.control.common.exception.ControlPlaneException;
import com.enterprise.ai.control.common.exception.ErrorCode;
import com.enterprise.ai.control.common.exception.ImmutableVersionException;
import com.enterprise.ai.control.common.identity.Actor;
import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.identity.SemanticVersion;
import com.enterprise.ai.control.common.lifecycle.LifecycleState;
import com.enterprise.ai.control.common.spec.ConfigurationSpec;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * One immutable version of one governed object.
 *
 * <p>The central aggregate of the plane, and the reason there are not ten
 * aggregates. A prompt version and a budget policy version differ only in
 * {@link #spec}; identity, lifecycle, authorship, approval and publication are
 * the same problem in both cases and are solved once here.
 *
 * <p>Every transition returns a new instance. That is not ceremony — it is what
 * makes the type safe to hand to a snapshot assembler that runs concurrently
 * with an approval, and what makes "the object changed under me" a detectable
 * condition ({@link #revision}) rather than a lost update.
 *
 * @param id            surrogate key; the natural key is (kind, objectId, version)
 * @param kind          which registry this belongs to
 * @param objectId      stable identifier, e.g. {@code customer-summary}
 * @param version       this version's number
 * @param state         where it is in the approval workflow
 * @param spec          the governed payload
 * @param specChecksum  SHA-256 of the canonical serialization of {@code spec}
 * @param changeReason  why this version exists; required, and read by approvers
 * @param createdBy     subject who authored it
 * @param createdAt     when it was authored
 * @param approvedBy    subject who approved it, once approved
 * @param approvedAt    when it was approved
 * @param publishedAt   when it first entered a published snapshot
 * @param revision      optimistic-lock counter, incremented on every transition
 */
public record ConfigurationVersion(
        UUID id,
        ConfigurationKind kind,
        String objectId,
        SemanticVersion version,
        LifecycleState state,
        ConfigurationSpec spec,
        String specChecksum,
        String changeReason,
        String createdBy,
        Instant createdAt,
        String approvedBy,
        Instant approvedAt,
        Instant publishedAt,
        long revision) {

    public ConfigurationVersion {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(objectId, "objectId");
        Objects.requireNonNull(version, "version");
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(spec, "spec");
        Objects.requireNonNull(createdBy, "createdBy");
        createdAt = createdAt == null ? Instant.now() : createdAt;
        if (spec.kind() != kind) {
            throw new IllegalArgumentException(
                    "specification is a " + spec.kind() + " but the version is a " + kind);
        }
    }

    /**
     * Creates the first draft of a new version.
     *
     * @param checksum canonical checksum of {@code spec}, computed by the registry
     */
    public static ConfigurationVersion draft(ConfigurationKind kind, String objectId,
                                             SemanticVersion version, ConfigurationSpec spec,
                                             String checksum, String changeReason, Actor author,
                                             Instant now) {
        return new ConfigurationVersion(UUID.randomUUID(), kind, objectId, version,
                LifecycleState.DRAFT, spec, checksum, changeReason, author.subject(), now,
                null, null, null, 0L);
    }

    /** Replaces the specification of a draft. */
    public ConfigurationVersion withSpec(ConfigurationSpec replacement, String checksum,
                                         String reason) {
        if (!state.isMutable()) {
            throw new ImmutableVersionException(kind, objectId, version.toString(), state);
        }
        return new ConfigurationVersion(id, kind, objectId, version, state, replacement, checksum,
                reason == null ? changeReason : reason, createdBy, createdAt,
                approvedBy, approvedAt, publishedAt, revision + 1);
    }

    /** Submits a draft for review, freezing its specification. */
    public ConfigurationVersion submitForReview() {
        state.requireTransitionTo(LifecycleState.UNDER_REVIEW);
        return transitioned(LifecycleState.UNDER_REVIEW, approvedBy, approvedAt, publishedAt);
    }

    /**
     * Records a reviewer's approval.
     *
     * <p>Refuses an approver who is the author. Separation of duties is enforced
     * in the domain rather than at the API edge because there is more than one
     * path to approval — the REST endpoint, a bulk operation, a future import —
     * and a rule that lives at one entrance is a rule with a side door.
     *
     * @throws ControlPlaneException if the approver authored this version
     */
    public ConfigurationVersion approve(Actor approver, Instant now) {
        state.requireTransitionTo(LifecycleState.APPROVED);
        if (createdBy.equals(approver.subject())) {
            throw new SeparationOfDutiesException(kind, objectId, version.toString(), approver.subject());
        }
        return transitioned(LifecycleState.APPROVED, approver.subject(), now, publishedAt);
    }

    /** Returns a version under review to its author for changes. */
    public ConfigurationVersion requestChanges() {
        state.requireTransitionTo(LifecycleState.DRAFT);
        // Approval stamps are cleared, not kept. A version that goes back for
        // changes and returns must be approved again; leaving the old stamp on it
        // would let an edit inherit a sign-off given for different content.
        return transitioned(LifecycleState.DRAFT, null, null, publishedAt);
    }

    /**
     * Marks this version as live.
     *
     * <p>{@code publishedAt} is set once and never overwritten, so a version that
     * is rolled back to still reports when it first went live — which is the
     * date a compliance question is asking about.
     */
    public ConfigurationVersion publish(Instant now) {
        state.requireTransitionTo(LifecycleState.PUBLISHED);
        return transitioned(LifecycleState.PUBLISHED, approvedBy, approvedAt,
                publishedAt == null ? now : publishedAt);
    }

    /** Steps a published version aside for a newer one. */
    public ConfigurationVersion deprecate() {
        state.requireTransitionTo(LifecycleState.DEPRECATED);
        return transitioned(LifecycleState.DEPRECATED, approvedBy, approvedAt, publishedAt);
    }

    /** Retires a version permanently. */
    public ConfigurationVersion archive() {
        state.requireTransitionTo(LifecycleState.ARCHIVED);
        return transitioned(LifecycleState.ARCHIVED, approvedBy, approvedAt, publishedAt);
    }

    private ConfigurationVersion transitioned(LifecycleState target, String approver,
                                              Instant approvalTime, Instant publicationTime) {
        return new ConfigurationVersion(id, kind, objectId, version, target, spec, specChecksum,
                changeReason, createdBy, createdAt, approver, approvalTime, publicationTime,
                revision + 1);
    }

    /** Whether this version may appear in a runtime configuration snapshot. */
    public boolean isRuntimeVisible() {
        return state.isRuntimeVisible();
    }

    /** Whether {@code other} carries an identical specification. */
    public boolean hasSameSpecAs(ConfigurationVersion other) {
        return other != null && specChecksum != null && specChecksum.equals(other.specChecksum);
    }

    /** Human-readable coordinates, used in messages and audit records. */
    public String coordinates() {
        return kind.path() + "/" + objectId + "@" + version;
    }

    /** Raised when an author attempts to approve their own work. */
    public static final class SeparationOfDutiesException extends ControlPlaneException {

        SeparationOfDutiesException(ConfigurationKind kind, String objectId, String version,
                                    String subject) {
            super(ErrorCode.FORBIDDEN,
                    "'" + subject + "' authored version " + version + " of " + kind + " '"
                            + objectId + "' and may not approve it");
        }
    }
}
