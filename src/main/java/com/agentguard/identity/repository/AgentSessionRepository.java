package com.agentguard.identity.repository;

import com.agentguard.identity.domain.AgentSessionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface AgentSessionRepository extends JpaRepository<AgentSessionEntity, String> {
    Optional<AgentSessionEntity> findByTaskId(String taskId);
    Optional<AgentSessionEntity> findByTaskIdAndStatus(String taskId, String status);
}
