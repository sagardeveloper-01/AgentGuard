package com.agentguard.trajectory.service;

import java.util.List;

public record TrajectoryRiskResult(
        double riskScore, // 0.0 to 1.0
        String riskCategory, // LOW, MEDIUM, HIGH, CRITICAL
        List<String> flaggedPatterns,
        String explanation
) {
    public static TrajectoryRiskResult low() {
        return new TrajectoryRiskResult(0.0, "LOW", List.of(), "Normal execution trajectory. No suspicious pattern sequences detected.");
    }
}
