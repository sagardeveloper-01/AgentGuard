-- =============================================================================
-- AgentGuard Schema Initialization V1
-- DB: PostgreSQL 16
-- Description: Core schema for identity, capability grants, persisted policies,
--              trajectory logs, HITL approvals, and cryptographic audit ledger.
-- =============================================================================

-- Enable UUID extension
CREATE EXTENSION IF NOT EXISTS "uuid-ossp";

-- 1. Identity & Principal Entities
CREATE TABLE agents (
    agent_id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    agent_type VARCHAR(64) NOT NULL,
    version VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE users (
    user_id VARCHAR(64) PRIMARY KEY,
    email VARCHAR(128) NOT NULL UNIQUE,
    full_name VARCHAR(128) NOT NULL,
    role VARCHAR(32) NOT NULL DEFAULT 'USER',
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE agent_sessions (
    session_id VARCHAR(64) PRIMARY KEY,
    agent_id VARCHAR(64) NOT NULL REFERENCES agents(agent_id),
    user_id VARCHAR(64) NOT NULL REFERENCES users(user_id),
    task_id VARCHAR(64) NOT NULL UNIQUE,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    started_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ended_at TIMESTAMP WITH TIME ZONE
);

CREATE TABLE task_contexts (
    task_id VARCHAR(64) PRIMARY KEY REFERENCES agent_sessions(task_id),
    session_id VARCHAR(64) NOT NULL REFERENCES agent_sessions(session_id),
    task_name VARCHAR(128) NOT NULL,
    goal_description TEXT NOT NULL,
    sensitivity_level VARCHAR(32) NOT NULL DEFAULT 'STANDARD',
    status VARCHAR(32) NOT NULL DEFAULT 'IN_PROGRESS',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Dynamic Capability Scopes
CREATE TABLE capability_grants (
    grant_id VARCHAR(64) PRIMARY KEY,
    agent_id VARCHAR(64) NOT NULL REFERENCES agents(agent_id),
    task_id VARCHAR(64) NOT NULL REFERENCES agent_sessions(task_id),
    allowed_tools TEXT NOT NULL, -- JSON Array of tool names: ["READ_DB", "HTTP_GET"]
    max_invocations INT NOT NULL DEFAULT 100,
    current_invocations INT NOT NULL DEFAULT 0,
    ttl_seconds INT NOT NULL DEFAULT 3600,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_capability_agent_task ON capability_grants(agent_id, task_id, status);

-- 3. Persisted Policies & Deterministic Rules
CREATE TABLE policies (
    policy_id VARCHAR(64) PRIMARY KEY,
    name VARCHAR(128) NOT NULL UNIQUE,
    description TEXT,
    priority INT NOT NULL DEFAULT 100,
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE policy_rules (
    rule_id VARCHAR(64) PRIMARY KEY,
    policy_id VARCHAR(64) NOT NULL REFERENCES policies(policy_id) ON DELETE CASCADE,
    tool_name VARCHAR(64) NOT NULL,
    action_type VARCHAR(64) NOT NULL,
    condition_spel TEXT, -- SpEL expression e.g. "#params.amount <= 5000"
    effect VARCHAR(32) NOT NULL DEFAULT 'ALLOW', -- ALLOW, DENY, REQUIRE_APPROVAL
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_policy_rules_tool_action ON policy_rules(tool_name, action_type);

-- 4. Trajectory Action Events
CREATE TABLE trajectory_events (
    event_id VARCHAR(64) PRIMARY KEY,
    task_id VARCHAR(64) NOT NULL REFERENCES agent_sessions(task_id),
    agent_id VARCHAR(64) NOT NULL REFERENCES agents(agent_id),
    tool_name VARCHAR(64) NOT NULL,
    action_type VARCHAR(64) NOT NULL,
    parameters_json JSONB,
    risk_score DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    execution_status VARCHAR(32) NOT NULL DEFAULT 'EXECUTED',
    timestamp TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_trajectory_task_ts ON trajectory_events(task_id, timestamp DESC);

-- 5. Human-in-the-Loop (HITL) Approval Requests
CREATE TABLE approval_requests (
    approval_id VARCHAR(64) PRIMARY KEY,
    task_id VARCHAR(64) NOT NULL REFERENCES agent_sessions(task_id),
    agent_id VARCHAR(64) NOT NULL REFERENCES agents(agent_id),
    tool_name VARCHAR(64) NOT NULL,
    action_type VARCHAR(64) NOT NULL,
    parameters_json JSONB,
    risk_score DOUBLE PRECISION NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING', -- PENDING, APPROVED, REJECTED, EXPIRED
    token_hash VARCHAR(128) NOT NULL,
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    decision_by VARCHAR(64),
    decided_at TIMESTAMP WITH TIME ZONE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_approval_status ON approval_requests(status, expires_at);

-- 6. Cryptographic Block-Linked Immutable Audit Ledger
CREATE TABLE audit_ledger_entries (
    audit_id BIGSERIAL PRIMARY KEY,
    entry_hash VARCHAR(64) NOT NULL UNIQUE,
    previous_hash VARCHAR(64) NOT NULL,
    agent_id VARCHAR(64) NOT NULL,
    user_id VARCHAR(64) NOT NULL,
    task_id VARCHAR(64) NOT NULL,
    tool_name VARCHAR(64) NOT NULL,
    action_type VARCHAR(64) NOT NULL,
    decision VARCHAR(32) NOT NULL, -- ALLOW, DENY, REQUIRE_HUMAN_APPROVAL
    risk_score DOUBLE PRECISION NOT NULL,
    explanation_json JSONB,
    timestamp TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX idx_audit_task_id ON audit_ledger_entries(task_id);
CREATE INDEX idx_audit_agent_id ON audit_ledger_entries(agent_id);
