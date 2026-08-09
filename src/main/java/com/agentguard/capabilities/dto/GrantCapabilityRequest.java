package com.agentguard.capabilities.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.Map;

public record GrantCapabilityRequest(
        @NotBlank String agentId,
        @NotBlank String taskId,
        @NotBlank String capabilityName,
        Map<String, Object> parameterConstraints,
        Integer maxInvocations,
        Integer ttlSeconds
) {}
