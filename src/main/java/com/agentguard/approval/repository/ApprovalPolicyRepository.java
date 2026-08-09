package com.agentguard.approval.repository;

import com.agentguard.approval.domain.ApprovalPolicyEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ApprovalPolicyRepository extends JpaRepository<ApprovalPolicyEntity, String> {
    List<ApprovalPolicyEntity> findByCapabilityName(String capabilityName);
}
