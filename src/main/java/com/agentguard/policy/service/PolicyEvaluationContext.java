package com.agentguard.policy.service;

import java.util.Map;

public record PolicyEvaluationContext(
        String agentId,
        String userId,
        String taskId,
        String toolName,
        String actionType,
        Map<String, Object> parameters
) {}
