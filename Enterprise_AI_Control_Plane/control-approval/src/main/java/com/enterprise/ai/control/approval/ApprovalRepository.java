package com.enterprise.ai.control.approval;

import com.enterprise.ai.control.approval.entity.ApprovalEntity;
import com.enterprise.ai.control.common.identity.ConfigurationKind;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

/** Every review decision ever recorded, including the ones that sent a version back. */
public interface ApprovalRepository extends JpaRepository<ApprovalEntity, UUID> {

    List<ApprovalEntity> findByKindAndObjectIdAndVersionOrderByDecidedAtAsc(
            ConfigurationKind kind, String objectId, String version);

    List<ApprovalEntity> findByKindAndObjectIdOrderByDecidedAtDesc(ConfigurationKind kind,
                                                                   String objectId);

    long countByReviewerAndDecision(String reviewer, ApprovalEntity.Decision decision);
}
