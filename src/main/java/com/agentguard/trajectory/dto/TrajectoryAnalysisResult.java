package com.agentguard.trajectory.dto;

import java.util.List;

public record TrajectoryAnalysisResult(
        boolean patternDetected,
        String patternName,
        String severity, // LOW, MEDIUM, HIGH, CRITICAL
        List<String> evidence,
        List<String> sequence,
        String explanation,
        String recommendedAction, // ALLOW, ENHANCED_CHECKS, REQUIRE_APPROVAL, DENY
        double cumulativeRiskScore
) {
    public static TrajectoryAnalysisResult none(double score) {
        return new TrajectoryAnalysisResult(
                false, "NONE", "LOW", List.of(), List.of(),
                "No suspicious trajectory sequence patterns detected.", "ALLOW", score);
    }
}
