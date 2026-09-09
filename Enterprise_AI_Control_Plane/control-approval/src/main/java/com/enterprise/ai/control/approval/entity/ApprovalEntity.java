package com.enterprise.ai.control.approval.entity;

import com.enterprise.ai.control.common.identity.ConfigurationKind;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/**
 * One reviewer's decision on one version.
 *
 * <p>Distinct from the {@code approved_by} stamp on the version itself, which
 * records only the decision that carried. This table records every decision,
 * including the rejections — so "this went through on the third attempt after
 * two reviewers sent it back" is answerable, and so is "who has been rejecting
 * this team's changes".
 *
 * <p>Append-only, like the audit trail. A reviewer who changes their mind
 * records a second decision; they do not edit the first.
 */
@Entity
@Table(name = "approvals", indexes = {
        @Index(name = "idx_approvals_target", columnList = "kind,object_id,version"),
        @Index(name = "idx_approvals_reviewer", columnList = "reviewer")
})
public class ApprovalEntity {

    @Id
    @Column(name = "approval_id", nullable = false, updatable = false)
    private UUID approvalId;

    @Enumerated(EnumType.STRING)
    @Column(name = "kind", nullable = false, updatable = false, length = 40)
    private ConfigurationKind kind;

    @Column(name = "object_id", nullable = false, updatable = false, length = 200)
    private String objectId;

    @Column(name = "version", nullable = false, updatable = false, length = 30)
    private String version;

    @Enumerated(EnumType.STRING)
    @Column(name = "decision", nullable = false, updatable = false, length = 30)
    private Decision decision;

    @Column(name = "reviewer", nullable = false, updatable = false, length = 200)
    private String reviewer;

    @Column(name = "reviewer_roles", updatable = false, length = 500)
    private String reviewerRoles;

    @Column(name = "comment", updatable = false, length = 2000)
    private String comment;

    @Column(name = "decided_at", nullable = false, updatable = false)
    private Instant decidedAt;

    @Column(name = "correlation_id", updatable = false, length = 100)
    private String correlationId;

    protected ApprovalEntity() {
        // for JPA
    }

    public static ApprovalEntity of(ConfigurationKind kind, String objectId, String version,
                                    Decision decision, String reviewer, String reviewerRoles,
                                    String comment, Instant decidedAt, String correlationId) {
        ApprovalEntity entity = new ApprovalEntity();
        entity.approvalId = UUID.randomUUID();
        entity.kind = kind;
        entity.objectId = objectId;
        entity.version = version;
        entity.decision = decision;
        entity.reviewer = reviewer;
        entity.reviewerRoles = reviewerRoles;
        entity.comment = comment;
        entity.decidedAt = decidedAt;
        entity.correlationId = correlationId;
        return entity;
    }

    public UUID getApprovalId() {
        return approvalId;
    }

    public ConfigurationKind getKind() {
        return kind;
    }

    public String getObjectId() {
        return objectId;
    }

    public String getVersion() {
        return version;
    }

    public Decision getDecision() {
        return decision;
    }

    public String getReviewer() {
        return reviewer;
    }

    public String getReviewerRoles() {
        return reviewerRoles;
    }

    public String getComment() {
        return comment;
    }

    public Instant getDecidedAt() {
        return decidedAt;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    /** What a reviewer decided. */
    public enum Decision {

        /** Accepted. The version becomes eligible for publication. */
        APPROVED,

        /** Sent back to its author. */
        CHANGES_REQUESTED
    }
}
