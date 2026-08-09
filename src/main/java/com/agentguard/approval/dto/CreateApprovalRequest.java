package com.agentguard.approval.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.Map;

public record CreateApprovalRequest(
        @NotBlank String agentId,
        @NotBlank String taskId,
        @NotBlank String toolId,
        @NotBlank String requestedCapability,
        @NotBlank String resource,
        @NotBlank String action,
        Map<String, Object> parameters,
        String riskLevel,
        String policyExplanation
) {}
