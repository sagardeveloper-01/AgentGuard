package com.agentguard.authorization.dto;

import java.time.Instant;
import java.util.Map;

public record AuthorizationContext(
        String agentId,
        String userId,
        String taskId,
        String capabilityName,
        String resource,
        String action,
        Map<String, Object> parameters,
        Instant timestamp,
        String recentTrajectorySummary
) {}
