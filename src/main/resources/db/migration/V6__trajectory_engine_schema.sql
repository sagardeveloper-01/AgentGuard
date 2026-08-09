-- =============================================================================
-- AgentGuard Schema Migration V6
-- DB: PostgreSQL 16
-- Description: Trajectory Event History & Trajectory Pattern Detections
-- =============================================================================

-- 1. Trajectory Events Table
CREATE TABLE IF NOT EXISTS trajectory_events (
    event_id VARCHAR(64) PRIMARY KEY,
    sequence_number INT NOT NULL,
    agent_id VARCHAR(64) NOT NULL REFERENCES agents(agent_id),
    user_id VARCHAR(64) NOT NULL REFERENCES users(user_id),
    task_id VARCHAR(64) NOT NULL,
    tool_id VARCHAR(64) NOT NULL,
    capability_name VARCHAR(64) NOT NULL,
    resource VARCHAR(64) NOT NULL,
    action VARCHAR(64) NOT NULL,
    decision VARCHAR(32) NOT NULL, -- ALLOW, DENY, REQUIRE_APPROVAL
    risk_score DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    correlation_id VARCHAR(64),
    timestamp TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 2. Trajectory Pattern Detections Table
CREATE TABLE IF NOT EXISTS trajectory_pattern_detections (
    detection_id VARCHAR(64) PRIMARY KEY,
    task_id VARCHAR(64) NOT NULL,
    agent_id VARCHAR(64) NOT NULL REFERENCES agents(agent_id),
    pattern_name VARCHAR(128) NOT NULL,
    severity VARCHAR(32) NOT NULL, -- LOW, MEDIUM, HIGH, CRITICAL
    recommended_action VARCHAR(32) NOT NULL, -- ALLOW, REQUIRE_APPROVAL, DENY
    evidence_json JSONB,
    explanation TEXT,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP
);

-- 3. Indexes for sequential lookup and task history resolution
CREATE INDEX IF NOT EXISTS idx_trajectory_events_task_seq ON trajectory_events(task_id, sequence_number ASC);
CREATE INDEX IF NOT EXISTS idx_trajectory_events_agent_time ON trajectory_events(agent_id, timestamp DESC);
