package com.agentguard.trajectory.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "trajectory_events")
public class TrajectoryEventEntity {

    @Id
    @Column(name = "event_id", length = 64)
    private String eventId;

    @Column(name = "sequence_number", nullable = false)
    private Integer sequenceNumber;

    @Column(name = "agent_id", nullable = false, length = 64)
    private String agentId;

    @Column(name = "user_id", nullable = false, length = 64)
    private String userId;

    @Column(name = "task_id", nullable = false, length = 64)
    private String taskId;

    @Column(name = "tool_id", nullable = false, length = 64)
    private String toolId;

    @Column(name = "capability_name", nullable = false, length = 64)
    private String capabilityName;

    @Column(name = "resource", nullable = false, length = 64)
    private String resource;

    @Column(name = "action", nullable = false, length = 64)
    private String action;

    @Column(name = "decision", nullable = false, length = 32)
    private String decision;

    @Column(name = "risk_score", nullable = false)
    private Double riskScore = 0.0;

    @Column(name = "correlation_id", length = 64)
    private String correlationId;

    @Column(name = "timestamp", nullable = false)
    private Instant timestamp = Instant.now();

    public TrajectoryEventEntity() {}

    public TrajectoryEventEntity(String eventId, Integer sequenceNumber, String agentId, String userId, String taskId, String toolId, String capabilityName, String resource, String action, String decision, Double riskScore, String correlationId, Instant timestamp) {
        this.eventId = eventId;
        this.sequenceNumber = sequenceNumber;
        this.agentId = agentId;
        this.userId = userId;
        this.taskId = taskId;
        this.toolId = toolId;
        this.capabilityName = capabilityName;
        this.resource = resource;
        this.action = action;
        this.decision = decision;
        this.riskScore = riskScore != null ? riskScore : 0.0;
        this.correlationId = correlationId;
        this.timestamp = timestamp != null ? timestamp : Instant.now();
    }

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }

    public Integer getSequenceNumber() { return sequenceNumber; }
    public void setSequenceNumber(Integer sequenceNumber) { this.sequenceNumber = sequenceNumber; }

    public String getAgentId() { return agentId; }
    public void setAgentId(String agentId) { this.agentId = agentId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }

    public String getToolId() { return toolId; }
    public void setToolId(String toolId) { this.toolId = toolId; }

    public String getCapabilityName() { return capabilityName; }
    public void setCapabilityName(String capabilityName) { this.capabilityName = capabilityName; }

    public String getResource() { return resource; }
    public void setResource(String resource) { this.resource = resource; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }

    public Double getRiskScore() { return riskScore; }
    public void setRiskScore(Double riskScore) { this.riskScore = riskScore; }

    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String eventId;
        private Integer sequenceNumber;
        private String agentId;
        private String userId;
        private String taskId;
        private String toolId;
        private String capabilityName;
        private String resource;
        private String action;
        private String decision;
        private Double riskScore = 0.0;
        private String correlationId;
        private Instant timestamp = Instant.now();

        public Builder eventId(String eventId) { this.eventId = eventId; return this; }
        public Builder sequenceNumber(Integer sequenceNumber) { this.sequenceNumber = sequenceNumber; return this; }
        public Builder agentId(String agentId) { this.agentId = agentId; return this; }
        public Builder userId(String userId) { this.userId = userId; return this; }
        public Builder taskId(String taskId) { this.taskId = taskId; return this; }
        public Builder toolId(String toolId) { this.toolId = toolId; return this; }
        public Builder capabilityName(String capabilityName) { this.capabilityName = capabilityName; return this; }
        public Builder resource(String resource) { this.resource = resource; return this; }
        public Builder action(String action) { this.action = action; return this; }
        public Builder decision(String decision) { this.decision = decision; return this; }
        public Builder riskScore(Double riskScore) { this.riskScore = riskScore; return this; }
        public Builder correlationId(String correlationId) { this.correlationId = correlationId; return this; }
        public Builder timestamp(Instant timestamp) { this.timestamp = timestamp; return this; }

        public TrajectoryEventEntity build() {
            return new TrajectoryEventEntity(eventId, sequenceNumber, agentId, userId, taskId, toolId, capabilityName, resource, action, decision, riskScore, correlationId, timestamp);
        }
    }
}
