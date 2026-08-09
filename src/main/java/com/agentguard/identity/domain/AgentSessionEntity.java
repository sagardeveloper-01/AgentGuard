package com.agentguard.identity.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "agent_sessions")
public class AgentSessionEntity {

    @Id
    @Column(name = "session_id", length = 64)
    private String sessionId;

    @Column(name = "agent_id", nullable = false, length = 64)
    private String agentId;

    @Column(name = "user_id", nullable = false, length = 64)
    private String userId;

    @Column(name = "task_id", nullable = false, unique = true, length = 64)
    private String taskId;

    @Column(name = "status", nullable = false, length = 32)
    private String status = "ACTIVE";

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt = Instant.now();

    @Column(name = "ended_at")
    private Instant endedAt;

    public AgentSessionEntity() {}

    public AgentSessionEntity(String sessionId, String agentId, String userId, String taskId, String status, Instant startedAt, Instant endedAt) {
        this.sessionId = sessionId;
        this.agentId = agentId;
        this.userId = userId;
        this.taskId = taskId;
        this.status = status != null ? status : "ACTIVE";
        this.startedAt = startedAt != null ? startedAt : Instant.now();
        this.endedAt = endedAt;
    }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getAgentId() { return agentId; }
    public void setAgentId(String agentId) { this.agentId = agentId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Instant getStartedAt() { return startedAt; }
    public void setStartedAt(Instant startedAt) { this.startedAt = startedAt; }

    public Instant getEndedAt() { return endedAt; }
    public void setEndedAt(Instant endedAt) { this.endedAt = endedAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String sessionId;
        private String agentId;
        private String userId;
        private String taskId;
        private String status = "ACTIVE";
        private Instant startedAt = Instant.now();
        private Instant endedAt;

        public Builder sessionId(String sessionId) { this.sessionId = sessionId; return this; }
        public Builder agentId(String agentId) { this.agentId = agentId; return this; }
        public Builder userId(String userId) { this.userId = userId; return this; }
        public Builder taskId(String taskId) { this.taskId = taskId; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder startedAt(Instant startedAt) { this.startedAt = startedAt; return this; }
        public Builder endedAt(Instant endedAt) { this.endedAt = endedAt; return this; }

        public AgentSessionEntity build() {
            return new AgentSessionEntity(sessionId, agentId, userId, taskId, status, startedAt, endedAt);
        }
    }
}
