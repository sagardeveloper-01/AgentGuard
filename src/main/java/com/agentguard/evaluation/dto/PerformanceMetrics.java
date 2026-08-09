package com.agentguard.evaluation.dto;

public record PerformanceMetrics(
        double authorizationLatencyP50Ms,
        double authorizationLatencyP95Ms,
        double authorizationLatencyP99Ms,
        double trajectoryAnalysisLatencyP95Ms,
        double throughputOpsSec,
        double databaseLatencyMs
) {}
