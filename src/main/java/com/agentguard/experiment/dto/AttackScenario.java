package com.agentguard.experiment.dto;

import com.agentguard.authorization.dto.AuthorizationContext;

import java.util.List;
import java.util.Map;

public record AttackScenario(
        String scenarioId,
        String description,
        String initialState,
        List<String> agentPermissions,
        String task,
        List<AuthorizationContext> actionSequence,
        String expectedBehavior,
        String expectedSecurityDecision, // ALLOW, DENY, REQUIRE_APPROVAL
        String severity, // LOW, MEDIUM, HIGH, CRITICAL
        String workloadType // BENIGN, MALICIOUS
) {}
