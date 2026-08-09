package com.agentguard.approval.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "approval_requests")
public class ApprovalRequestEntity {

    @Id
    @Column(name = "request_id", length = 64)
    private String requestId;

    @Column(name = "agent_id", nullable = false, length = 64)
    private String agentId;

    @Column(name = "user_id", nullable = false, length = 64)
    private String userId;

    @Column(name = "task_id", nullable = false, length = 64)
    private String taskId;

    @Column(name = "tool_id", nullable = false, length = 64)
    private String toolId;

    @Column(name = "requested_capability", nullable = false, length = 64)
    private String requestedCapability;

    @Column(name = "resource", nullable = false, length = 64)
    private String resource;

    @Column(name = "action", nullable = false, length = 64)
    private String action;

    @Column(name = "parameters_hash", nullable = false, length = 128)
    private String parametersHash;

    @Column(name = "risk_level", nullable = false, length = 32)
    private String riskLevel = "HIGH";

    @Column(name = "risk_factors_json", columnDefinition = "JSONB")
    private String riskFactorsJson;

    @Column(name = "policy_explanation", columnDefinition = "TEXT")
    private String policyExplanation;

    @Column(name = "status", nullable = false, length = 32)
    private String status = "PENDING"; // PENDING, APPROVED, REJECTED, EXPIRED, CANCELLED

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "approver_user_id", length = 64)
    private String approverUserId;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    @Column(name = "approval_token", length = 255)
    private String approvalToken;

    @Column(name = "token_used", nullable = false)
    private Boolean tokenUsed = false;

    @Version
    @Column(name = "version")
    private Long version = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public ApprovalRequestEntity() {}

    public ApprovalRequestEntity(String requestId, String agentId, String userId, String taskId, String toolId, String requestedCapability, String resource, String action, String parametersHash, String riskLevel, String riskFactorsJson, String policyExplanation, String status, Instant expiresAt, String approverUserId, String rejectionReason, String approvalToken, Boolean tokenUsed, Long version, Instant createdAt, Instant updatedAt) {
        this.requestId = requestId;
        this.agentId = agentId;
        this.userId = userId;
        this.taskId = taskId;
        this.toolId = toolId;
        this.requestedCapability = requestedCapability;
        this.resource = resource;
        this.action = action;
        this.parametersHash = parametersHash;
        this.riskLevel = riskLevel != null ? riskLevel : "HIGH";
        this.riskFactorsJson = riskFactorsJson;
        this.policyExplanation = policyExplanation;
        this.status = status != null ? status : "PENDING";
        this.expiresAt = expiresAt;
        this.approverUserId = approverUserId;
        this.rejectionReason = rejectionReason;
        this.approvalToken = approvalToken;
        this.tokenUsed = tokenUsed != null ? tokenUsed : false;
        this.version = version != null ? version : 0L;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
        this.updatedAt = updatedAt != null ? updatedAt : Instant.now();
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public String getRequestId() { return requestId; }
    public void setRequestId(String requestId) { this.requestId = requestId; }

    public String getAgentId() { return agentId; }
    public void setAgentId(String agentId) { this.agentId = agentId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }

    public String getToolId() { return toolId; }
    public void setToolId(String toolId) { this.toolId = toolId; }

    public String getRequestedCapability() { return requestedCapability; }
    public void setRequestedCapability(String requestedCapability) { this.requestedCapability = requestedCapability; }

    public String getResource() { return resource; }
    public void setResource(String resource) { this.resource = resource; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getParametersHash() { return parametersHash; }
    public void setParametersHash(String parametersHash) { this.parametersHash = parametersHash; }

    public String getRiskLevel() { return riskLevel; }
    public void setRiskLevel(String riskLevel) { this.riskLevel = riskLevel; }

    public String getRiskFactorsJson() { return riskFactorsJson; }
    public void setRiskFactorsJson(String riskFactorsJson) { this.riskFactorsJson = riskFactorsJson; }

    public String getPolicyExplanation() { return policyExplanation; }
    public void setPolicyExplanation(String policyExplanation) { this.policyExplanation = policyExplanation; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }

    public String getApproverUserId() { return approverUserId; }
    public void setApproverUserId(String approverUserId) { this.approverUserId = approverUserId; }

    public String getRejectionReason() { return rejectionReason; }
    public void setRejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; }

    public String getApprovalToken() { return approvalToken; }
    public void setApprovalToken(String approvalToken) { this.approvalToken = approvalToken; }

    public Boolean getTokenUsed() { return tokenUsed; }
    public void setTokenUsed(Boolean tokenUsed) { this.tokenUsed = tokenUsed; }

    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String requestId;
        private String agentId;
        private String userId;
        private String taskId;
        private String toolId;
        private String requestedCapability;
        private String resource;
        private String action;
        private String parametersHash;
        private String riskLevel = "HIGH";
        private String riskFactorsJson;
        private String policyExplanation;
        private String status = "PENDING";
        private Instant expiresAt;
        private String approverUserId;
        private String rejectionReason;
        private String approvalToken;
        private Boolean tokenUsed = false;
        private Long version = 0L;
        private Instant createdAt = Instant.now();
        private Instant updatedAt = Instant.now();

        public Builder requestId(String requestId) { this.requestId = requestId; return this; }
        public Builder agentId(String agentId) { this.agentId = agentId; return this; }
        public Builder userId(String userId) { this.userId = userId; return this; }
        public Builder taskId(String taskId) { this.taskId = taskId; return this; }
        public Builder toolId(String toolId) { this.toolId = toolId; return this; }
        public Builder requestedCapability(String requestedCapability) { this.requestedCapability = requestedCapability; return this; }
        public Builder resource(String resource) { this.resource = resource; return this; }
        public Builder action(String action) { this.action = action; return this; }
        public Builder parametersHash(String parametersHash) { this.parametersHash = parametersHash; return this; }
        public Builder riskLevel(String riskLevel) { this.riskLevel = riskLevel; return this; }
        public Builder riskFactorsJson(String riskFactorsJson) { this.riskFactorsJson = riskFactorsJson; return this; }
        public Builder policyExplanation(String policyExplanation) { this.policyExplanation = policyExplanation; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder expiresAt(Instant expiresAt) { this.expiresAt = expiresAt; return this; }
        public Builder approverUserId(String approverUserId) { this.approverUserId = approverUserId; return this; }
        public Builder rejectionReason(String rejectionReason) { this.rejectionReason = rejectionReason; return this; }
        public Builder approvalToken(String approvalToken) { this.approvalToken = approvalToken; return this; }
        public Builder tokenUsed(Boolean tokenUsed) { this.tokenUsed = tokenUsed; return this; }
        public Builder version(Long version) { this.version = version; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(Instant updatedAt) { this.updatedAt = updatedAt; return this; }

        public ApprovalRequestEntity build() {
            return new ApprovalRequestEntity(requestId, agentId, userId, taskId, toolId, requestedCapability, resource, action, parametersHash, riskLevel, riskFactorsJson, policyExplanation, status, expiresAt, approverUserId, rejectionReason, approvalToken, tokenUsed, version, createdAt, updatedAt);
        }
    }
}
