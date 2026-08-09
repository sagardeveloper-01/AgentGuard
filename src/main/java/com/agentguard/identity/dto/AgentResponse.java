package com.agentguard.identity.dto;

import java.time.Instant;

public record AgentResponse(
        String agentId,
        String ownerUserId,
        String name,
        String agentType,
        String version,
        String status,
        Instant createdAt,
        Instant updatedAt
) {}
