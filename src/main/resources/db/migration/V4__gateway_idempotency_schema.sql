-- =============================================================================
-- AgentGuard Schema Migration V4
-- DB: PostgreSQL 16
-- Description: Interception Tool Gateway Idempotency Storage & Downstream Registry
-- =============================================================================

-- 1. Gateway Idempotency Records Table
CREATE TABLE IF NOT EXISTS gateway_idempotency_records (
    idempotency_key VARCHAR(128) PRIMARY KEY,
    request_id VARCHAR(64) NOT NULL,
    agent_id VARCHAR(64) NOT NULL REFERENCES agents(agent_id),
    user_id VARCHAR(64) NOT NULL REFERENCES users(user_id),
    task_id VARCHAR(64) NOT NULL,
    tool_id VARCHAR(64) NOT NULL,
    response_payload_json JSONB,
    status VARCHAR(32) NOT NULL DEFAULT 'COMPLETED', -- COMPLETED, FAILED
    expires_at TIMESTAMP WITH TIME ZONE NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Downstream Tool Adapter Registry
CREATE TABLE IF NOT EXISTS downstream_tool_registry (
    tool_id VARCHAR(64) PRIMARY KEY,
    tool_name VARCHAR(128) NOT NULL,
    adapter_type VARCHAR(64) NOT NULL, -- PAYMENT_SERVICE, CUSTOMER_SERVICE, ORDER_SERVICE, EMAIL_SERVICE
    timeout_ms INT NOT NULL DEFAULT 5000,
    retry_count INT NOT NULL DEFAULT 0,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3. Indexes for idempotency lookup and audit tracking
CREATE INDEX IF NOT EXISTS idx_idempotency_expires ON gateway_idempotency_records(idempotency_key, expires_at);
CREATE INDEX IF NOT EXISTS idx_idempotency_agent ON gateway_idempotency_records(agent_id, created_at DESC);
