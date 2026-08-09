package com.agentguard.evaluation.dto;

public record ReliabilityMetrics(
        double eventLossRate,
        double duplicateHandlingSuccessRate,
        double recoveryTimeMs,
        double failClosedComplianceRate
) {}
