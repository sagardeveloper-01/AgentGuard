package com.agentguard.trajectory.service;

import com.agentguard.trajectory.dto.TrajectoryAnalysisResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class TrajectoryEngineImpl implements TrajectoryEngine {

    private static final Logger log = LoggerFactory.getLogger(TrajectoryEngineImpl.class);

    private final TrajectoryEngineService trajectoryEngineService;

    public TrajectoryEngineImpl(TrajectoryEngineService trajectoryEngineService) {
        this.trajectoryEngineService = trajectoryEngineService;
    }

    @Override
    public TrajectoryRiskResult recordAndAnalyze(String taskId, String agentId, String toolName, String actionType, Map<String, Object> parameters) {
        String capability = toolName + "." + actionType.toLowerCase();
        TrajectoryAnalysisResult result = trajectoryEngineService.recordAndEvaluate(
                null, agentId, "usr_system", taskId, toolName, capability, toolName.toLowerCase(), actionType, "ALLOW", 0.0, null, Instant.now());

        String category = result.severity();
        log.info("Trajectory evaluation for task {}: risk={}/1.0 ({})", taskId, result.cumulativeRiskScore(), category);

        List<String> flaggedPatterns = result.patternDetected() ? List.of(result.patternName()) : List.of();
        return new TrajectoryRiskResult(result.cumulativeRiskScore(), category, flaggedPatterns, result.explanation());
    }
}
