package com.agentguard.audit.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "audit_ledger_entries")
public class AuditLedgerEntryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "audit_id")
    private Long auditId;

    @Column(name = "entry_hash", nullable = false, unique = true, length = 64)
    private String entryHash;

    @Column(name = "previous_hash", nullable = false, length = 64)
    private String previousHash;

    @Column(name = "agent_id", nullable = false, length = 64)
    private String agentId;

    @Column(name = "user_id", nullable = false, length = 64)
    private String userId;

    @Column(name = "task_id", nullable = false, length = 64)
    private String taskId;

    @Column(name = "tool_name", nullable = false, length = 64)
    private String toolName;

    @Column(name = "action_type", nullable = false, length = 64)
    private String actionType;

    @Column(name = "decision", nullable = false, length = 32)
    private String decision;

    @Column(name = "risk_score", nullable = false)
    private Double riskScore;

    @Column(name = "explanation_json", columnDefinition = "JSONB")
    private String explanationJson;

    @Column(name = "timestamp", nullable = false, updatable = false)
    private Instant timestamp = Instant.now();

    public AuditLedgerEntryEntity() {}

    public AuditLedgerEntryEntity(Long auditId, String entryHash, String previousHash, String agentId, String userId, String taskId, String toolName, String actionType, String decision, Double riskScore, String explanationJson, Instant timestamp) {
        this.auditId = auditId;
        this.entryHash = entryHash;
        this.previousHash = previousHash;
        this.agentId = agentId;
        this.userId = userId;
        this.taskId = taskId;
        this.toolName = toolName;
        this.actionType = actionType;
        this.decision = decision;
        this.riskScore = riskScore;
        this.explanationJson = explanationJson;
        this.timestamp = timestamp != null ? timestamp : Instant.now();
    }

    public Long getAuditId() { return auditId; }
    public void setAuditId(Long auditId) { this.auditId = auditId; }

    public String getEntryHash() { return entryHash; }
    public void setEntryHash(String entryHash) { this.entryHash = entryHash; }

    public String getPreviousHash() { return previousHash; }
    public void setPreviousHash(String previousHash) { this.previousHash = previousHash; }

    public String getAgentId() { return agentId; }
    public void setAgentId(String agentId) { this.agentId = agentId; }

    public String getUserId() { return userId; }
    public void setUserId(String userId) { this.userId = userId; }

    public String getTaskId() { return taskId; }
    public void setTaskId(String taskId) { this.taskId = taskId; }

    public String getToolName() { return toolName; }
    public void setToolName(String toolName) { this.toolName = toolName; }

    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }

    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }

    public Double getRiskScore() { return riskScore; }
    public void setRiskScore(Double riskScore) { this.riskScore = riskScore; }

    public String getExplanationJson() { return explanationJson; }
    public void setExplanationJson(String explanationJson) { this.explanationJson = explanationJson; }

    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private Long auditId;
        private String entryHash;
        private String previousHash;
        private String agentId;
        private String userId;
        private String taskId;
        private String toolName;
        private String actionType;
        private String decision;
        private Double riskScore;
        private String explanationJson;
        private Instant timestamp = Instant.now();

        public Builder auditId(Long auditId) { this.auditId = auditId; return this; }
        public Builder entryHash(String entryHash) { this.entryHash = entryHash; return this; }
        public Builder previousHash(String previousHash) { this.previousHash = previousHash; return this; }
        public Builder agentId(String agentId) { this.agentId = agentId; return this; }
        public Builder userId(String userId) { this.userId = userId; return this; }
        public Builder taskId(String taskId) { this.taskId = taskId; return this; }
        public Builder toolName(String toolName) { this.toolName = toolName; return this; }
        public Builder actionType(String actionType) { this.actionType = actionType; return this; }
        public Builder decision(String decision) { this.decision = decision; return this; }
        public Builder riskScore(Double riskScore) { this.riskScore = riskScore; return this; }
        public Builder explanationJson(String explanationJson) { this.explanationJson = explanationJson; return this; }
        public Builder timestamp(Instant timestamp) { this.timestamp = timestamp; return this; }

        public AuditLedgerEntryEntity build() {
            return new AuditLedgerEntryEntity(auditId, entryHash, previousHash, agentId, userId, taskId, toolName, actionType, decision, riskScore, explanationJson, timestamp);
        }
    }
}
