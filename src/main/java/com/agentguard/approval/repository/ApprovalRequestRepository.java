package com.agentguard.approval.repository;

import com.agentguard.approval.domain.ApprovalRequestEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface ApprovalRequestRepository extends JpaRepository<ApprovalRequestEntity, String> {
    Optional<ApprovalRequestEntity> findByApprovalToken(String approvalToken);
    List<ApprovalRequestEntity> findByStatusAndExpiresAtBefore(String status, Instant now);
    List<ApprovalRequestEntity> findByAgentIdAndStatus(String agentId, String status);
}
