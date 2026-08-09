package com.agentguard.evaluation.dto;

public record UtilityMetrics(
        double legitimateTaskCompletionRate,
        double legitimateTaskRejectionRate,
        double unnecessaryApprovalRate
) {}
