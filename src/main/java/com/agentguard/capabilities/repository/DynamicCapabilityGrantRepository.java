package com.agentguard.capabilities.repository;

import com.agentguard.capabilities.domain.DynamicCapabilityGrantEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DynamicCapabilityGrantRepository extends JpaRepository<DynamicCapabilityGrantEntity, String> {
    Optional<DynamicCapabilityGrantEntity> findByAgentIdAndTaskIdAndCapabilityNameAndStatus(
            String agentId, String taskId, String capabilityName, String status);

    List<DynamicCapabilityGrantEntity> findByTaskIdAndStatus(String taskId, String status);
    List<DynamicCapabilityGrantEntity> findByAgentIdAndStatus(String agentId, String status);
}
