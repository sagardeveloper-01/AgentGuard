package com.agentguard.identity.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "task_contexts")
public class TaskContextEntity {

    @Id
    @Column(name = "task_id", length = 64)
    private String taskId;

    @Column(name = "session_id", nullable = false, length = 64)
    private String sessionId;

    @Column(name = "task_name", nullable = false, length = 128)
    private String taskName;

    @Column(name = "goal_description", nullable = false, columnDefinition = "TEXT")
    private String goalDescription;

    @Column(name = "sensitivity_level", nullable = false, length = 32)
    private String sensitivityLevel = "STANDARD";

    @Column(name = "status", nullable = false, length = 32)
    private String status = "IN_PROGRESS";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public TaskContextEntity() {}

    public TaskContextEntity(String taskId, String sessionId, String taskName, String goalDescription, String sensitivityLevel, String status, Instant createdAt) {
        this.taskId = taskId;
        this.sessionId = sessionId;
        this.taskName = taskName;
        this.goalDescription = goalDescription;
        this.sensitivityLevel = sensitivityLevel != null ? sensitivityLevel : "STANDARD";
        this.status = status != null ? status : "IN_PROGRESS";
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }

    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }

    public String getTaskName() { return taskName; }
    public void setTaskName(String taskName) { this.taskName = taskName; }

    public String getGoalDescription() { return goalDescription; }
    public void setGoalDescription(String goalDescription) { this.goalDescription = goalDescription; }

    public String getSensitivityLevel() { return sensitivityLevel; }
    public void setSensitivityLevel(String sensitivityLevel) { this.sensitivityLevel = sensitivityLevel; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String taskId;
        private String sessionId;
        private String taskName;
        private String goalDescription;
        private String sensitivityLevel = "STANDARD";
        private String status = "IN_PROGRESS";
        private Instant createdAt = Instant.now();

        public Builder taskId(String taskId) { this.taskId = taskId; return this; }
        public Builder sessionId(String sessionId) { this.sessionId = sessionId; return this; }
        public Builder taskName(String taskName) { this.taskName = taskName; return this; }
        public Builder goalDescription(String goalDescription) { this.goalDescription = goalDescription; return this; }
        public Builder sensitivityLevel(String sensitivityLevel) { this.sensitivityLevel = sensitivityLevel; return this; }
        public Builder status(String status) { this.status = status; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public TaskContextEntity build() {
            return new TaskContextEntity(taskId, sessionId, taskName, goalDescription, sensitivityLevel, status, createdAt);
        }
    }
}
