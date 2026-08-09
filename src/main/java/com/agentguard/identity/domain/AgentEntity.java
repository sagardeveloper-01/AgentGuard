package com.agentguard.identity.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "agents")
public class AgentEntity {

    @Id
    @Column(name = "agent_id", length = 64)
    private String agentId;

    @Column(name = "owner_user_id", length = 64)
    private String ownerUserId;

    @Column(name = "name", nullable = false, length = 128)
    private String name;

    @Column(name = "agent_type", nullable = false, length = 64)
    private String agentType;

    @Column(name = "version", nullable = false, length = 32)
    private String version;

    @Column(name = "status", nullable = false, length = 32)
    private String status = "ACTIVE"; // ACTIVE, SUSPENDED, REVOKED

    @Version
    @Column(name = "version_opt")
    private Long versionOpt = 0L;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public AgentEntity() {}

    public AgentEntity(String agentId, String ownerUserId, String name, String agentType, String version, String status, Long versionOpt, Instant createdAt, Instant updatedAt) {
        this.agentId = agentId;
        this.ownerUserId = ownerUserId;
        this.name = name;
        this.agentType = agentType;
        this.version = version;
        this.status = status != null ? status : "ACTIVE";
        this.versionOpt = versionOpt != null ? versionOpt : 0L;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
        this.updatedAt = updatedAt != null ? updatedAt : Instant.now();
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public String getAgentId() { return agentId; }
    public void setAgentId(String agentId) { this.agentId = agentId; }

    public String getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(String ownerUserId) { this.ownerUserId = ownerUserId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getAgentType() { return agentType; }
    public void setAgentType(String agentType) { this.agentType = agentType; }

    public String getVersion() { return version; }
    public void setVersion(String version) { this.version = version; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Long getVersionOpt() { return versionOpt; }
    public void setVersionOpt(Long versionOpt) { this.versionOpt = versionOpt; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String agentId;
        private String ownerUserId;
        private String name;
        private String agentType;
        private String version;
        private String status = "ACTIVE";
        private Long versionOpt = 0L;
        private Instant createdAt = Instant.now();
        private Instant updatedAt = Instant.now();

        public Builder agentId(String agentId) { this.agentId = agentId; return this; }
        public Builder ownerUserId(String ownerUserId) { this.ownerUserId = ownerUserId; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public Builder agentType(String agentType) { this.agentType = agentType; return this; }
        public Builder version(String version) { this.version = version; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder versionOpt(Long versionOpt) { this.versionOpt = versionOpt; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(Instant updatedAt) { this.updatedAt = updatedAt; return this; }

        public AgentEntity build() {
            return new AgentEntity(agentId, ownerUserId, name, agentType, version, status, versionOpt, createdAt, updatedAt);
        }
    }
}
