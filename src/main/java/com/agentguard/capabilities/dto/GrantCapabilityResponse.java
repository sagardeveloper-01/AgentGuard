package com.agentguard.capabilities.dto;

import java.time.Instant;

public record GrantCapabilityResponse(
        String grantId,
        String agentId,
        String userId,
        String taskId,
        String capabilityName,
        String parameterConstraintsJson,
        Integer maxInvocations,
        Integer currentInvocations,
        Instant expiresAt,
        String status,
        Instant createdAt
) {}
