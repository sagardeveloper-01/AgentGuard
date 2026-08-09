package com.agentguard.experiment.dto;

import java.util.List;

public record ExperimentSummaryReport(
        int totalScenarios,
        String systemMode,
        int attacksPrevented,
        int attacksBypassed,
        int falsePositives,
        double preventionRatePercentage,
        double averageLatencyMs,
        List<ScenarioExecutionResult> results
) {}
