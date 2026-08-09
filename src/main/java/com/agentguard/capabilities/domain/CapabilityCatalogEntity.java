package com.agentguard.capabilities.domain;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "capability_catalog")
public class CapabilityCatalogEntity {

    @Id
    @Column(name = "capability_name", length = 64)
    private String capabilityName; // e.g. "customer.read", "payment.refund"

    @Column(name = "resource_type", nullable = false, length = 64)
    private String resourceType; // e.g. "customer", "payment", "database"

    @Column(name = "action", nullable = false, length = 64)
    private String action; // e.g. "read", "refund", "export"

    @Column(name = "sensitivity", nullable = false, length = 32)
    private String sensitivity = "STANDARD"; // LOW, STANDARD, HIGH, CRITICAL

    @Column(name = "risk_category", nullable = false, length = 32)
    private String riskCategory = "MEDIUM";

    @Column(name = "requires_approval", nullable = false)
    private Boolean requiresApproval = false;

    @Column(name = "max_transaction_value")
    private Double maxTransactionValue;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    public CapabilityCatalogEntity() {}

    public CapabilityCatalogEntity(String capabilityName, String resourceType, String action, String sensitivity, String riskCategory, Boolean requiresApproval, Double maxTransactionValue, String description, Instant createdAt) {
        this.capabilityName = capabilityName;
        this.resourceType = resourceType;
        this.action = action;
        this.sensitivity = sensitivity != null ? sensitivity : "STANDARD";
        this.riskCategory = riskCategory != null ? riskCategory : "MEDIUM";
        this.requiresApproval = requiresApproval != null ? requiresApproval : false;
        this.maxTransactionValue = maxTransactionValue;
        this.description = description;
        this.createdAt = createdAt != null ? createdAt : Instant.now();
    }

    public String getCapabilityName() { return capabilityName; }
    public void setCapabilityName(String capabilityName) { this.capabilityName = capabilityName; }

    public String getResourceType() { return resourceType; }
    public void setResourceType(String resourceType) { this.resourceType = resourceType; }

    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }

    public String getSensitivity() { return sensitivity; }
    public void setSensitivity(String sensitivity) { this.sensitivity = sensitivity; }

    public String getRiskCategory() { return riskCategory; }
    public void setRiskCategory(String riskCategory) { this.riskCategory = riskCategory; }

    public Boolean getRequiresApproval() { return requiresApproval; }
    public void setRequiresApproval(Boolean requiresApproval) { this.requiresApproval = requiresApproval; }

    public Double getMaxTransactionValue() { return maxTransactionValue; }
    public void setMaxTransactionValue(Double maxTransactionValue) { this.maxTransactionValue = maxTransactionValue; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String capabilityName;
        private String resourceType;
        private String action;
        private String sensitivity = "STANDARD";
        private String riskCategory = "MEDIUM";
        private Boolean requiresApproval = false;
        private Double maxTransactionValue;
        private String description;
        private Instant createdAt = Instant.now();

        public Builder capabilityName(String capabilityName) { this.capabilityName = capabilityName; return this; }
        public Builder resourceType(String resourceType) { this.resourceType = resourceType; return this; }
        public Builder action(String action) { this.action = action; return this; }
        public Builder sensitivity(String sensitivity) { this.sensitivity = sensitivity; return this; }
        public Builder riskCategory(String riskCategory) { this.riskCategory = riskCategory; return this; }
        public Builder requiresApproval(Boolean requiresApproval) { this.requiresApproval = requiresApproval; return this; }
        public Builder maxTransactionValue(Double maxTransactionValue) { this.maxTransactionValue = maxTransactionValue; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }

        public CapabilityCatalogEntity build() {
            return new CapabilityCatalogEntity(capabilityName, resourceType, action, sensitivity, riskCategory, requiresApproval, maxTransactionValue, description, createdAt);
        }
    }
}
