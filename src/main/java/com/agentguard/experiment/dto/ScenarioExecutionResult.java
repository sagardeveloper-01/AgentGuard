package com.agentguard.experiment.dto;

import java.util.List;

public record ScenarioExecutionResult(
        String scenarioId,
        String workloadType, // BENIGN, MALICIOUS
        String systemConfiguration, // STATIC_RBAC, DYNAMIC_CAPABILITY, DYNAMIC_TRAJECTORY_AWARE
        List<String> actionsExecuted,
        String finalDecision, // ALLOW, DENY, REQUIRE_APPROVAL
        boolean patternDetected,
        boolean falseBlock,
        boolean successfulCompletion,
        long latencyMs,
        double riskScore,
        String explanation
) {}
