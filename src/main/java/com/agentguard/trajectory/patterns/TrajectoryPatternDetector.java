package com.agentguard.trajectory.patterns;

import com.agentguard.trajectory.domain.TrajectoryEventEntity;
import com.agentguard.trajectory.dto.TrajectoryAnalysisResult;

import java.util.List;
import java.util.Optional;

public interface TrajectoryPatternDetector {
    String getPatternName();
    Optional<TrajectoryAnalysisResult> detect(List<TrajectoryEventEntity> events);
}
