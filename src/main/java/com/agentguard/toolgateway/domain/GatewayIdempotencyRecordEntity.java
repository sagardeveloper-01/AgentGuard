package com.agentguard.toolgateway.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "gateway_idempotency_records")
public class GatewayIdempotencyRecordEntity {

    @Id
    @Column(name = "idempotency_key", length = 128)
    private String idempotencyKey;

    @Column(name = "request_id", nullable = false, length = 64)
    private String requestId;

    @Column(name = "agent_id", nullable = false, length = 64)
    private String agentId;

    @Column(name = "user_id", nullable = false, length = 64)
    private String userId;

    @Column(name = "task_id", nullable = false, length = 64)
    private String taskId;

    @Column(name = "tool_id", nullable = false, length = 64)
    private String toolId;

    @Column(name = "response_payload_json", columnDefinition = "JSONB")
    private String responsePayloadJson;

    @Column(name = "status", nullable = false, length = 32)
    private String status = "COMPLETED";

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public GatewayIdempotencyRecordEntity() {}

    public GatewayIdempotencyRecordEntity(String idempotencyKey, String requestId, String agentId, String userId, String taskId, String toolId, String responsePayloadJson, String status, Instant expiresAt, Instant createdAt) {
        this.idempotencyKey = idempotencyKey;
        this.requestId = requestId;
        this.agentId = agentId;
        this.userId = userId;
        this.taskId = taskId;
        this.toolId = toolId;
        this.responsePayloadJson = responsePayloadJson;
        this.status = status != null ? status : "COMPLETED";
        this.expiresAt = expiresAt;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }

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

    public String getResponsePayloadJson() { return responsePayloadJson; }
    public void setResponsePayloadJson(String responsePayloadJson) { this.responsePayloadJson = responsePayloadJson; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String idempotencyKey;
        private String requestId;
        private String agentId;
        private String userId;
        private String taskId;
        private String toolId;
        private String responsePayloadJson;
        private String status = "COMPLETED";
        private Instant expiresAt;
        private Instant createdAt = Instant.now();

        public Builder idempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; return this; }
        public Builder requestId(String requestId) { this.requestId = requestId; return this; }
        public Builder agentId(String agentId) { this.agentId = agentId; return this; }
        public Builder userId(String userId) { this.userId = userId; return this; }
        public Builder taskId(String taskId) { this.taskId = taskId; return this; }
        public Builder toolId(String toolId) { this.toolId = toolId; return this; }
        public Builder responsePayloadJson(String responsePayloadJson) { this.responsePayloadJson = responsePayloadJson; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder expiresAt(Instant expiresAt) { this.expiresAt = expiresAt; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public GatewayIdempotencyRecordEntity build() {
            return new GatewayIdempotencyRecordEntity(idempotencyKey, requestId, agentId, userId, taskId, toolId, responsePayloadJson, status, expiresAt, createdAt);
        }
    }
}
