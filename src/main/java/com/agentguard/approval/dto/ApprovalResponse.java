package com.agentguard.approval.dto;

import java.time.Instant;

public record ApprovalResponse(
        String requestId,
        String agentId,
        String userId,
        String taskId,
        String toolId,
        String requestedCapability,
        String resource,
        String action,
        String riskLevel,
        String policyExplanation,
        String status,
        Instant expiresAt,
        String approverUserId,
        String rejectionReason,
        String approvalToken,
        Boolean tokenUsed,
        Instant createdAt
) {}
