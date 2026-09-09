package com.enterprise.ai.control.approval;

import com.enterprise.ai.control.approval.entity.ApprovalEntity;
import com.enterprise.ai.control.common.domain.ConfigurationVersion;
import com.enterprise.ai.control.common.exception.AuthorizationException;
import com.enterprise.ai.control.common.exception.ConfigurationNotFoundException;
import com.enterprise.ai.control.common.identity.Actor;
import com.enterprise.ai.control.common.identity.Authorization;
import com.enterprise.ai.control.common.identity.ConfigurationKind;
import com.enterprise.ai.control.common.identity.Permission;
import com.enterprise.ai.control.common.identity.Role;
import com.enterprise.ai.control.common.identity.SemanticVersion;
import com.enterprise.ai.control.common.spec.GuardrailPolicySpec;
import com.enterprise.ai.control.registry.ConfigurationRegistry;
import java.time.Clock;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

/**
 * The review and approval workflow, for every registry.
 *
 * <p>Sits above {@link ConfigurationRegistry} and adds the two things a state
 * machine cannot decide for itself: whether <em>this</em> actor may make
 * <em>this</em> transition, and a record of every decision including the ones
 * that went the other way.
 *
 * <h2>Where each rule lives</h2>
 *
 * <p>Three checks guard an approval, in three different places, on purpose:
 *
 * <ul>
 *   <li><strong>Is the transition legal?</strong> In {@code LifecycleState}. A
 *       property of the workflow, identical everywhere.
 *   <li><strong>Is the approver the author?</strong> In {@code ConfigurationVersion}.
 *       A property of the version, and enforced in the aggregate so it holds on
 *       every path — this service, a bulk operation, anything added later.
 *   <li><strong>Does this actor hold the role?</strong> Here. It is the only one
 *       of the three that depends on who is asking, and the only one that a
 *       deployment might reasonably configure differently.
 * </ul>
 *
 * <p>Spreading them would be a smell if they were the same kind of rule. They
 * are not, and collapsing them into one place would mean either the domain
 * importing an authorization model or the workflow re-implementing a state
 * machine.
 */
public class ApprovalWorkflow {

    private static final Logger log = LoggerFactory.getLogger(ApprovalWorkflow.class);

    private final ConfigurationRegistry registry;
    private final ApprovalRepository approvals;
    private final Clock clock;

    public ApprovalWorkflow(ConfigurationRegistry registry, ApprovalRepository approvals,
                            Clock clock) {
        this.registry = registry;
        this.approvals = approvals;
        this.clock = clock;
    }

    /**
     * Submits a draft for review.
     *
     * <p>Permitted to the version's author regardless of role scoping. Someone
     * who was allowed to write a draft must be allowed to ask for it to be
     * looked at; refusing would leave the draft stranded with no route forward.
     */
    @Transactional
    public ConfigurationVersion submit(ConfigurationKind kind, String objectId,
                                       SemanticVersion version, Actor actor, String correlationId) {
        ConfigurationVersion existing = require(kind, objectId, version);
        if (!existing.createdBy().equals(actor.subject())) {
            Authorization.require(actor, Permission.SUBMIT);
            Authorization.require(actor, Permission.AUTHOR, kind);
        }
        return registry.submitForReview(kind, objectId, version, actor, correlationId);
    }

    /**
     * Approves a version under review.
     *
     * @throws AuthorizationException if the actor holds no role that may approve
     *                                in this registry, or if the change needs a
     *                                security administrator and the actor is not one
     */
    @Transactional
    public ConfigurationVersion approve(ConfigurationKind kind, String objectId,
                                        SemanticVersion version, Actor approver, String comment,
                                        String correlationId) {
        Authorization.require(approver, Permission.APPROVE, kind);
        ConfigurationVersion existing = require(kind, objectId, version);
        requireSecurityReviewWhenNeeded(existing, approver);

        ConfigurationVersion approved = registry.approve(kind, objectId, version, approver, comment,
                correlationId);
        record(kind, objectId, version, ApprovalEntity.Decision.APPROVED, approver, comment,
                correlationId);
        log.info("approved {} by={} roles={}", approved.coordinates(), approver.subject(),
                approver.roles());
        return approved;
    }

    /** Sends a version under review back to its author, with a mandatory comment. */
    @Transactional
    public ConfigurationVersion requestChanges(ConfigurationKind kind, String objectId,
                                               SemanticVersion version, Actor reviewer,
                                               String comment, String correlationId) {
        Authorization.require(reviewer, Permission.APPROVE, kind);
        ConfigurationVersion changed = registry.requestChanges(kind, objectId, version, reviewer,
                comment, correlationId);
        record(kind, objectId, version, ApprovalEntity.Decision.CHANGES_REQUESTED, reviewer, comment,
                correlationId);
        return changed;
    }

    /** Promotes an approved version to published. */
    @Transactional
    public ConfigurationVersion publish(ConfigurationKind kind, String objectId,
                                        SemanticVersion version, Actor actor, String correlationId) {
        Authorization.require(actor, Permission.PUBLISH_VERSION);
        return registry.publishVersion(kind, objectId, version, actor, correlationId);
    }

    /**
     * Restores a previously published version.
     *
     * <p>A distinct permission from {@link Permission#PUBLISH_VERSION}, because
     * rollback is the operation performed under pressure, at the point where
     * something has already gone wrong, by whoever is on call. Requiring a role
     * held by fewer people would be exactly wrong; requiring a role held by more
     * would be worse. It is its own decision.
     */
    @Transactional
    public ConfigurationVersion rollback(ConfigurationKind kind, String objectId,
                                         SemanticVersion version, Actor actor,
                                         String correlationId) {
        Authorization.require(actor, Permission.ROLLBACK);
        return registry.publishVersion(kind, objectId, version, actor, correlationId);
    }

    /** Every decision recorded against one version, oldest first. */
    @Transactional(readOnly = true)
    public List<ApprovalEntity> decisionsFor(ConfigurationKind kind, String objectId,
                                             SemanticVersion version) {
        return approvals.findByKindAndObjectIdAndVersionOrderByDecidedAtAsc(kind, objectId,
                version.toString());
    }

    /** Everything currently awaiting a reviewer, across every registry. */
    @Transactional(readOnly = true)
    public List<ConfigurationVersion> pendingReviews() {
        return registry.reviewQueue();
    }

    /**
     * Requires a security administrator for guardrail changes above the baseline.
     *
     * <p>The escalation exists because the ordinary reviewer pool is drawn from
     * the teams whose work the guardrail constrains. Approving a relaxation of
     * the control that is currently blocking your release is a conflict of
     * interest that role scoping alone does not catch — {@code REVIEWER} cannot
     * approve guardrails at all, but {@code AI_ARCHITECT} could otherwise
     * approve one attached to their own platform change.
     */
    private static void requireSecurityReviewWhenNeeded(ConfigurationVersion version,
                                                        Actor approver) {
        if (!(version.spec() instanceof GuardrailPolicySpec guardrail)) {
            return;
        }
        if (!guardrail.severity().requiresSecurityReview()) {
            return;
        }
        boolean isSecurityAdministrator = Authorization.rolesOf(approver)
                .contains(Role.SECURITY_ADMINISTRATOR);
        if (!isSecurityAdministrator) {
            throw new AuthorizationException(
                    "'" + approver.subject() + "' may not approve a " + guardrail.severity()
                            + " guardrail policy; a security administrator must review it");
        }
    }

    private ConfigurationVersion require(ConfigurationKind kind, String objectId,
                                         SemanticVersion version) {
        return registry.version(kind, objectId, version)
                .orElseThrow(() -> new ConfigurationNotFoundException(kind, objectId,
                        version.toString()));
    }

    private void record(ConfigurationKind kind, String objectId, SemanticVersion version,
                        ApprovalEntity.Decision decision, Actor reviewer, String comment,
                        String correlationId) {
        approvals.save(ApprovalEntity.of(kind, objectId, version.toString(), decision,
                reviewer.subject(), String.join(",", reviewer.roles()), comment, clock.instant(),
                correlationId));
    }
}
