-- =============================================================================
-- AgentGuard Schema Migration V7
-- DB: PostgreSQL 16
-- Description: Human-in-the-Loop Security Approval Engine & Approval Policies
-- =============================================================================

-- 1. Approval Requests Table
CREATE TABLE IF NOT EXISTS approval_requests (
    request_id VARCHAR(64) PRIMARY KEY,
    agent_id VARCHAR(64) NOT NULL REFERENCES agents(agent_id),
    user_id VARCHAR(64) NOT NULL REFERENCES users(user_id),
    task_id VARCHAR(64) NOT NULL,
    tool_id VARCHAR(64) NOT NULL,
    requested_capability VARCHAR(64) NOT NULL,
    resource VARCHAR(64) NOT NULL,
    action VARCHAR(64) NOT NULL,
    parameters_hash VARCHAR(128) NOT NULL,
    risk_level VARCHAR(32) NOT NULL DEFAULT 'HIGH',
    risk_factors_json JSONB,
    policy_explanation TEXT,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING', -- PENDING, APPROVED, REJECTED, EXPIRED, CANCELLED
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    approver_user_id VARCHAR(64) REFERENCES users(user_id),
    rejection_reason TEXT,
    approval_token VARCHAR(255),
    token_used BOOLEAN NOT NULL DEFAULT FALSE,
    version BIGINT NOT NULL DEFAULT 0, -- JPA Optimistic Locking Version
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Configurable Approval Policies Table
CREATE TABLE IF NOT EXISTS approval_policies (
    rule_id VARCHAR(64) PRIMARY KEY,
    capability_name VARCHAR(64) NOT NULL,
    min_amount DOUBLE PRECISION,
    required_role VARCHAR(64) NOT NULL DEFAULT 'ROLE_SECURITY_OFFICER',
    allow_self_approval BOOLEAN NOT NULL DEFAULT FALSE,
    description TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3. Indexes for fast status resolution and concurrency checks
CREATE INDEX IF NOT EXISTS idx_approval_status_expires ON approval_requests(status, expires_at);
CREATE INDEX IF NOT EXISTS idx_approval_agent_user ON approval_requests(agent_id, user_id, status);
