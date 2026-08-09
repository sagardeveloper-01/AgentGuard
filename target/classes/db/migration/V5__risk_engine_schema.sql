-- =============================================================================
-- AgentGuard Schema Migration V5
-- DB: PostgreSQL 16
-- Description: Explainable Runtime Risk Engine Assessment Records & Metrics
-- =============================================================================

-- 1. Risk Assessment Records Table
CREATE TABLE IF NOT EXISTS risk_assessment_records (
    assessment_id VARCHAR(64) PRIMARY KEY,
    agent_id VARCHAR(64) NOT NULL REFERENCES agents(agent_id),
    user_id VARCHAR(64) NOT NULL REFERENCES users(user_id),
    task_id VARCHAR(64) NOT NULL,
    capability_name VARCHAR(64) NOT NULL,
    risk_score DOUBLE PRECISION NOT NULL,
    risk_level VARCHAR(32) NOT NULL, -- LOW, MEDIUM, HIGH, CRITICAL
    recommended_decision VARCHAR(32) NOT NULL, -- ALLOW, ENHANCED_CHECKS, REQUIRE_APPROVAL, DENY
    risk_factors_json JSONB,
    explanation TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Performance indexes for risk analytics
CREATE INDEX IF NOT EXISTS idx_risk_assessment_agent ON risk_assessment_records(agent_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_risk_assessment_level ON risk_assessment_records(risk_level, created_at DESC);
