package com.agentguard.policy.domain;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "policies")
public class PolicyEntity {

    @Id
    @Column(name = "policy_id", length = 64)
    private String policyId;

    @Column(name = "name", nullable = false, unique = true, length = 128)
    private String name;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Column(name = "priority", nullable = false)
    private Integer priority = 100;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled = true;

    @OneToMany(mappedBy = "policy", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<PolicyRuleEntity> rules = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public PolicyEntity() {}

    public PolicyEntity(String policyId, String name, String description, Integer priority, Boolean enabled, List<PolicyRuleEntity> rules, Instant createdAt, Instant updatedAt) {
        this.policyId = policyId;
        this.name = name;
        this.description = description;
        this.priority = priority != null ? priority : 100;
        this.enabled = enabled != null ? enabled : true;
        this.rules = rules != null ? rules : new ArrayList<>();
        this.createdAt = createdAt != null ? createdAt : Instant.now();
        this.updatedAt = updatedAt != null ? updatedAt : Instant.now();
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public String getPolicyId() { return policyId; }
    public void setPolicyId(String policyId) { this.policyId = policyId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }

    public Boolean getEnabled() { return enabled; }
    public void setEnabled(Boolean enabled) { this.enabled = enabled; }

    public List<PolicyRuleEntity> getRules() { return rules; }
    public void setRules(List<PolicyRuleEntity> rules) { this.rules = rules; }

    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public static Builder builder() { return new Builder(); }

    public static class Builder {
        private String policyId;
        private String name;
        private String description;
        private Integer priority = 100;
        private Boolean enabled = true;
        private List<PolicyRuleEntity> rules = new ArrayList<>();
        private Instant createdAt = Instant.now();
        private Instant updatedAt = Instant.now();

        public Builder policyId(String policyId) { this.policyId = policyId; return this; }
        public Builder name(String name) { this.name = name; return this; }
        public Builder description(String description) { this.description = description; return this; }
        public Builder priority(Integer priority) { this.priority = priority; return this; }
        public Builder enabled(Boolean enabled) { this.enabled = enabled; return this; }
        public Builder rules(List<PolicyRuleEntity> rules) { this.rules = rules; return this; }
        public Builder createdAt(Instant createdAt) { this.createdAt = createdAt; return this; }
        public Builder updatedAt(Instant updatedAt) { this.updatedAt = updatedAt; return this; }

        public PolicyEntity build() {
            return new PolicyEntity(policyId, name, description, priority, enabled, rules, createdAt, updatedAt);
        }
    }
}
