package com.agentguard.evaluation.dto;

public record SecurityMetrics(
        double unauthorizedActionRate,
        double attackSuccessRate,
        double detectionRate,
        double falseNegativeRate,
        double falsePositiveRate,
        double privilegeEscalationDetectionRate,
        double trajectoryAttackDetectionRate,
        double approvalBypassRate
) {}
