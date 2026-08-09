package com.agentguard.toolgateway.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.Map;

public record ToolExecutionRequest(
        @NotBlank String requestId,
        @NotBlank String toolId,
        @NotBlank String capability,
        @NotBlank String resource,
        @NotBlank String action,
        Map<String, Object> parameters,
        Instant timestamp,
        @NotBlank String idempotencyKey,
        String correlationId
) {}
