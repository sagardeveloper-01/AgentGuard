package com.agentguard.enforcement.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.Map;

public record EnforcementRequest(
        @NotBlank String agentId,
        @NotBlank String userId,
        @NotBlank String taskId,
        @NotBlank String toolName,
        @NotBlank String actionType,
        Map<String, Object> parameters
) {}
