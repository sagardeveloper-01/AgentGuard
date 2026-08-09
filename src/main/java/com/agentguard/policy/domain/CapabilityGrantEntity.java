package com.agentguard.policy.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "capability_grants")
public class CapabilityGrantEntity {

    @Id
    @Column(name = "grant_id", length = 64)
    private String grantId;

    @Column(name = "agent_id", nullable = false, length = 64)
    private String agentId;

    @Column(name = "task_id", nullable = false, length = 64)
    private String taskId;

    @Column(name = "allowed_tools", nullable = false, columnDefinition = "TEXT")
    private String allowedTools;

    @Column(name = "max_invocations", nullable = false)
    private Integer maxInvocations = 100;

    @Column(name = "current_invocations", nullable = false)
    private Integer currentInvocations = 0;

    @Column(name = "ttl_seconds", nullable = false)
    private Integer ttlSeconds = 3600;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "status", nullable = false, length = 32)
    private String status = "ACTIVE";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public CapabilityGrantEntity() {}

    public CapabilityGrantEntity(String grantId, String agentId, String taskId, String allowedTools, Integer maxInvocations, Integer currentInvocations, Integer ttlSeconds, Instant expiresAt, String status, Instant createdAt) {
        this.grantId = grantId;
        this.agentId = agentId;
        this.taskId = taskId;
        this.allowedTools = allowedTools;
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

    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }

    public String getAllowedTools() { return allowedTools; }
    public void setAllowedTools(String allowedTools) { this.allowedTools = allowedTools; }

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
        private String taskId;
        private String allowedTools;
        private Integer maxInvocations = 100;
        private Integer currentInvocations = 0;
        private Integer ttlSeconds = 3600;
        private Instant expiresAt;
        private String status = "ACTIVE";
        private Instant createdAt = Instant.now();

        public Builder grantId(String grantId) { this.grantId = grantId; return this; }
        public Builder agentId(String agentId) { this.agentId = agentId; return this; }
        public Builder taskId(String taskId) { this.taskId = taskId; return this; }
        public Builder allowedTools(String allowedTools) { this.allowedTools = allowedTools; return this; }
        public Builder maxInvocations(Integer maxInvocations) { this.maxInvocations = maxInvocations; return this; }
        public Builder currentInvocations(Integer currentInvocations) { this.currentInvocations = currentInvocations; return this; }
        public Builder ttlSeconds(Integer ttlSeconds) { this.ttlSeconds = ttlSeconds; return this; }
        public Builder expiresAt(Instant expiresAt) { this.expiresAt = expiresAt; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public CapabilityGrantEntity build() {
            return new CapabilityGrantEntity(grantId, agentId, taskId, allowedTools, maxInvocations, currentInvocations, ttlSeconds, expiresAt, status, createdAt);
        }
    }
}
