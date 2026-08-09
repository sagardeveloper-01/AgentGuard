package com.agentguard.policy.repository;

import com.agentguard.policy.domain.CapabilityGrantEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Optional;

@Repository
public interface CapabilityGrantRepository extends JpaRepository<CapabilityGrantEntity, String> {
    Optional<CapabilityGrantEntity> findByAgentIdAndTaskIdAndStatus(String agentId, String taskId, String status);
    Optional<CapabilityGrantEntity> findByAgentIdAndTaskIdAndStatusAndExpiresAtAfter(
            String agentId, String taskId, String status, Instant now);
}
