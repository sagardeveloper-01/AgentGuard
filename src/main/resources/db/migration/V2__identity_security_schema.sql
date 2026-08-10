-- =============================================================================
-- AgentGuard Schema Migration V2
-- DB: PostgreSQL 16
-- Description: Expansion for identity security, BCrypt credentials, ownership
--              delegation, optimistic locking, and IDOR protection indexes.
-- =============================================================================

-- 1. Add BCrypt password_hash and optimistic locking version to users
ALTER TABLE users ADD COLUMN IF NOT EXISTS password_hash VARCHAR(255);
ALTER TABLE users ADD COLUMN IF NOT EXISTS version BIGINT NOT NULL DEFAULT 0;

-- 2. Add owner_user_id FK and optimistic locking version to agents
ALTER TABLE agents ADD COLUMN IF NOT EXISTS owner_user_id VARCHAR(64) REFERENCES users(user_id);
ALTER TABLE agents ADD COLUMN IF NOT EXISTS version_opt BIGINT NOT NULL DEFAULT 0;

-- 3. Add performance and IDOR lookup indexes
CREATE INDEX IF NOT EXISTS idx_users_email ON users(email);
CREATE INDEX IF NOT EXISTS idx_agents_owner_status ON agents(owner_user_id, status);
CREATE INDEX IF NOT EXISTS idx_agents_status ON agents(status);
