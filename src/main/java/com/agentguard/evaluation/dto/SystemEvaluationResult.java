package com.agentguard.evaluation.dto;

public record SystemEvaluationResult(
        SystemBaselineMode mode,
        SecurityMetrics securityMetrics,
        UtilityMetrics utilityMetrics,
        PerformanceMetrics performanceMetrics,
        ReliabilityMetrics reliabilityMetrics,
        int truePositives,
        int falsePositives,
        int trueNegatives,
        int falseNegatives
) {}
