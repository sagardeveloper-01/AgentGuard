package com.agentguard.trajectory.repository;

import com.agentguard.trajectory.domain.TrajectoryEventEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TrajectoryEventRepository extends JpaRepository<TrajectoryEventEntity, String> {
    List<TrajectoryEventEntity> findByTaskIdOrderBySequenceNumberAsc(String taskId);
    List<TrajectoryEventEntity> findByAgentIdOrderByTimestampDesc(String agentId);
}
