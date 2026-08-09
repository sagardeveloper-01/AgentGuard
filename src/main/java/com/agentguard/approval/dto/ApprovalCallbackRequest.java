package com.agentguard.approval.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.Map;

public record ApprovalCallbackRequest(
        @NotBlank String approvalToken,
        @NotBlank String requestId,
        Map<String, Object> parameters
) {}
