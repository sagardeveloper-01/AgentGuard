-- =============================================================================
-- AgentGuard Schema Migration V3
-- DB: PostgreSQL 16
-- Description: Dynamic Capability Catalog & Dynamic Task-Scoped Grants
--              with fine-grained parameter constraints and metadata.
-- =============================================================================

-- 1. Capability System Catalog
CREATE TABLE IF NOT EXISTS capability_catalog (
    capability_name VARCHAR(64) PRIMARY KEY,
    resource_type VARCHAR(64) NOT NULL,
    action VARCHAR(64) NOT NULL,
    sensitivity VARCHAR(32) NOT NULL DEFAULT 'STANDARD', -- LOW, STANDARD, HIGH, CRITICAL
    risk_category VARCHAR(32) NOT NULL DEFAULT 'MEDIUM',
    requires_approval BOOLEAN NOT NULL DEFAULT FALSE,
    max_transaction_value DOUBLE PRECISION,
    description TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Dynamic Task-Scoped Capability Grants
CREATE TABLE IF NOT EXISTS dynamic_capability_grants (
    grant_id VARCHAR(64) PRIMARY KEY,
    agent_id VARCHAR(64) NOT NULL REFERENCES agents(agent_id),
    user_id VARCHAR(64) NOT NULL REFERENCES users(user_id),
    task_id VARCHAR(64) NOT NULL,
    capability_name VARCHAR(64) NOT NULL REFERENCES capability_catalog(capability_name),
    parameter_constraints_json JSONB,
    max_invocations INT NOT NULL DEFAULT 100,
    current_invocations INT NOT NULL DEFAULT 0,
    ttl_seconds INT NOT NULL DEFAULT 3600,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE', -- ACTIVE, REVOKED, EXPIRED, EXHAUSTED
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3. Indexes for fast capability authorization queries
CREATE INDEX IF NOT EXISTS idx_capability_grant_lookup 
    ON dynamic_capability_grants(agent_id, task_id, capability_name, status);

CREATE INDEX IF NOT EXISTS idx_capability_grant_user 
    ON dynamic_capability_grants(user_id, status);
