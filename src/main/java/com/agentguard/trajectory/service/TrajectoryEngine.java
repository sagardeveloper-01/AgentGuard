package com.agentguard.trajectory.service;

import java.util.Map;

public interface TrajectoryEngine {
    TrajectoryRiskResult recordAndAnalyze(String taskId, String agentId, String toolName, String actionType, Map<String, Object> parameters);
}
