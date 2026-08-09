package com.agentguard.policy.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "policy_rules")
public class PolicyRuleEntity {

    @Id
    @Column(name = "rule_id", length = 64)
    private String ruleId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "policy_id", nullable = false)
    private PolicyEntity policy;

    @Column(name = "tool_name", nullable = false, length = 64)
    private String toolName;

    @Column(name = "action_type", nullable = false, length = 64)
    private String actionType;

    @Column(name = "condition_spel", columnDefinition = "TEXT")
    private String conditionSpel;

    @Column(name = "effect", nullable = false, length = 32)
    private String effect = "ALLOW";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public PolicyRuleEntity() {}

    public PolicyRuleEntity(String ruleId, PolicyEntity policy, String toolName, String actionType, String conditionSpel, String effect, Instant createdAt) {
        this.ruleId = ruleId;
        this.policy = policy;
        this.toolName = toolName;
        this.actionType = actionType;
        this.conditionSpel = conditionSpel;
        this.effect = effect != null ? effect : "ALLOW";
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    public String getRuleId() { return ruleId; }
    public void setRuleId(String ruleId) { this.ruleId = ruleId; }

    public PolicyEntity getPolicy() { return policy; }
    public void setPolicy(PolicyEntity policy) { this.policy = policy; }

    public String getToolName() { return toolName; }
    public void setToolName(String toolName) { this.toolName = toolName; }

    public String getActionType() { return actionType; }
    public void setActionType(String actionType) { this.actionType = actionType; }

    public String getConditionSpel() { return conditionSpel; }
    public void setConditionSpel(String conditionSpel) { this.conditionSpel = conditionSpel; }

    public String getEffect() { return effect; }
    public void setEffect(String effect) { this.effect = effect; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String ruleId;
        private PolicyEntity policy;
        private String toolName;
        private String actionType;
        private String conditionSpel;
        private String effect = "ALLOW";
        private Instant createdAt = Instant.now();

        public Builder ruleId(String ruleId) { this.ruleId = ruleId; return this; }
        public Builder policy(PolicyEntity policy) { this.policy = policy; return this; }
        public Builder toolName(String toolName) { this.toolName = toolName; return this; }
        public Builder actionType(String actionType) { this.actionType = actionType; return this; }
        public Builder conditionSpel(String conditionSpel) { this.conditionSpel = conditionSpel; return this; }
        public Builder effect(String effect) { this.effect = effect; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public PolicyRuleEntity build() {
            return new PolicyRuleEntity(ruleId, policy, toolName, actionType, conditionSpel, effect, createdAt);
        }
    }
}
