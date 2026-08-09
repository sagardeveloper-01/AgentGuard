package com.agentguard.identity.repository;

import com.agentguard.identity.domain.AgentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AgentRepository extends JpaRepository<AgentEntity, String> {
    Optional<AgentEntity> findByAgentIdAndStatus(String agentId, String status);
    List<AgentEntity> findByOwnerUserId(String ownerUserId);
    Optional<AgentEntity> findByAgentIdAndOwnerUserId(String agentId, String ownerUserId);
}
