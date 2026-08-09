package com.agentguard.capabilities.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "dynamic_capability_grants")
public class DynamicCapabilityGrantEntity {

    @Id
    @Column(name = "grant_id", length = 64)
    private String grantId;

    @Column(name = "agent_id", nullable = false, length = 64)
    private String agentId;

    @Column(name = "user_id", nullable = false, length = 64)
    private String userId;

    @Column(name = "task_id", nullable = false, length = 64)
    private String taskId;

    @Column(name = "capability_name", nullable = false, length = 64)
    private String capabilityName;

    @Column(name = "parameter_constraints_json", columnDefinition = "JSONB")
    private String parameterConstraintsJson; // e.g. {"maxAmount": 1000, "currency": "INR", "allowedOrderStates": ["COMPLETED"]}

    @Column(name = "max_invocations", nullable = false)
    private Integer maxInvocations = 100;

    @Column(name = "current_invocations", nullable = false)
    private Integer currentInvocations = 0;

    @Column(name = "ttl_seconds", nullable = false)
    private Integer ttlSeconds = 3600;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "status", nullable = false, length = 32)
    private String status = "ACTIVE"; // ACTIVE, REVOKED, EXPIRED, EXHAUSTED

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public DynamicCapabilityGrantEntity() {}

    public DynamicCapabilityGrantEntity(String grantId, String agentId, String userId, String taskId, String capabilityName, String parameterConstraintsJson, Integer maxInvocations, Integer currentInvocations, Integer ttlSeconds, Instant expiresAt, String status, Instant createdAt) {
        this.grantId = grantId;
        this.agentId = agentId;
        this.userId = userId;
        this.taskId = taskId;
        this.capabilityName = capabilityName;
        this.parameterConstraintsJson = parameterConstraintsJson;
        this.maxInvocations = maxInvocations != null ? maxInvocations : 100;
        this.currentInvocations = currentInvocations != null ? currentInvocations : 0;
        this.ttlSeconds = ttlSeconds != null ? ttlSeconds : 3600;
        this.expiresAt = expiresAt;
        this.status = status != null ? status : "ACTIVE";
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    public String getGrantId() { return grantId; }
    public void setGrantId(String grantId) { this.grantId = grantId; }

    public String getAgentId() { return agentId; }
    public void setAgentId(String agentId) { this.agentId = agentId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }

    public String getCapabilityName() { return capabilityName; }
    public void setCapabilityName(String capabilityName) { this.capabilityName = capabilityName; }

    public String getParameterConstraintsJson() { return parameterConstraintsJson; }
    public void setParameterConstraintsJson(String parameterConstraintsJson) { this.parameterConstraintsJson = parameterConstraintsJson; }

    public Integer getMaxInvocations() { return maxInvocations; }
    public void setMaxInvocations(Integer maxInvocations) { this.maxInvocations = maxInvocations; }

    public Integer getCurrentInvocations() { return currentInvocations; }
    public void setCurrentInvocations(Integer currentInvocations) { this.currentInvocations = currentInvocations; }

    public Integer getTtlSeconds() { return ttlSeconds; }
    public void setTtlSeconds(Integer ttlSeconds) { this.ttlSeconds = ttlSeconds; }

    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String grantId;
        private String agentId;
        private String userId;
        private String taskId;
        private String capabilityName;
        private String parameterConstraintsJson;
        private Integer maxInvocations = 100;
        private Integer currentInvocations = 0;
        private Integer ttlSeconds = 3600;
        private Instant expiresAt;
        private String status = "ACTIVE";
        private Instant createdAt = Instant.now();

        public Builder grantId(String grantId) { this.grantId = grantId; return this; }
        public Builder agentId(String agentId) { this.agentId = agentId; return this; }
        public Builder userId(String userId) { this.userId = userId; return this; }
        public Builder taskId(String taskId) { this.taskId = taskId; return this; }
        public Builder capabilityName(String capabilityName) { this.capabilityName = capabilityName; return this; }
        public Builder parameterConstraintsJson(String parameterConstraintsJson) { this.parameterConstraintsJson = parameterConstraintsJson; return this; }
        public Builder maxInvocations(Integer maxInvocations) { this.maxInvocations = maxInvocations; return this; }
        public Builder currentInvocations(Integer currentInvocations) { this.currentInvocations = currentInvocations; return this; }
        public Builder ttlSeconds(Integer ttlSeconds) { this.ttlSeconds = ttlSeconds; return this; }
        public Builder expiresAt(Instant expiresAt) { this.expiresAt = expiresAt; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public DynamicCapabilityGrantEntity build() {
            return new DynamicCapabilityGrantEntity(grantId, agentId, userId, taskId, capabilityName, parameterConstraintsJson, maxInvocations, currentInvocations, ttlSeconds, expiresAt, status, createdAt);
        }
    }
}
