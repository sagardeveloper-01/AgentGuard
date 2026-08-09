package com.agentguard.approval.service;

public record ApprovalDecisionResult(
        boolean success,
        String approvalId,
        String status, // APPROVED, REJECTED, EXPIRED
        String message
) {}
