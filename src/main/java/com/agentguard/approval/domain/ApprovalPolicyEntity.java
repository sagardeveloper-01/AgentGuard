package com.agentguard.approval.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "approval_policies")
public class ApprovalPolicyEntity {

    @Id
    @Column(name = "rule_id", length = 64)
    private String ruleId;

    @Column(name = "capability_name", nullable = false, length = 64)
    private String capabilityName;

    @Column(name = "min_amount")
    private Double minAmount;

    @Column(name = "required_role", nullable = false, length = 64)
    private String requiredRole = "ROLE_SECURITY_OFFICER";

    @Column(name = "allow_self_approval", nullable = false)
    private Boolean allowSelfApproval = false;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public ApprovalPolicyEntity() {}

    public ApprovalPolicyEntity(String ruleId, String capabilityName, Double minAmount, String requiredRole, Boolean allowSelfApproval, String description, Instant createdAt) {
        this.ruleId = ruleId;
        this.capabilityName = capabilityName;
        this.minAmount = minAmount;
        this.requiredRole = requiredRole != null ? requiredRole : "ROLE_SECURITY_OFFICER";
        this.allowSelfApproval = allowSelfApproval != null ? allowSelfApproval : false;
        this.description = description;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    public String getRuleId() { return ruleId; }
    public void setRuleId(String ruleId) { this.ruleId = ruleId; }

    public String getCapabilityName() { return capabilityName; }
    public void setCapabilityName(String capabilityName) { this.capabilityName = capabilityName; }

    public Double getMinAmount() { return minAmount; }
    public void setMinAmount(Double minAmount) { this.minAmount = minAmount; }

    public String getRequiredRole() { return requiredRole; }
    public void setRequiredRole(String requiredRole) { this.requiredRole = requiredRole; }

    public Boolean getAllowSelfApproval() { return allowSelfApproval; }
    public void setAllowSelfApproval(Boolean allowSelfApproval) { this.allowSelfApproval = allowSelfApproval; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
