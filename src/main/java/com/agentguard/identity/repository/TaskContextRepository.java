package com.agentguard.identity.repository;

import com.agentguard.identity.domain.TaskContextEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface TaskContextRepository extends JpaRepository<TaskContextEntity, String> {
    Optional<TaskContextEntity> findByTaskId(String taskId);
}
