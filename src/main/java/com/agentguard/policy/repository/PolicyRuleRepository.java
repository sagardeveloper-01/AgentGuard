package com.agentguard.policy.repository;

import com.agentguard.policy.domain.PolicyRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PolicyRuleRepository extends JpaRepository<PolicyRuleEntity, String> {
    List<PolicyRuleEntity> findByToolNameAndActionType(String toolName, String actionType);
}
