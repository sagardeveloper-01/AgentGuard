# AgentGuard Domain Model Specification

## 1. Overview & Domain Architecture

The AgentGuard domain model captures the core concepts required for dynamic, trajectory-aware runtime authorization for autonomous AI agents. The domain model follows **Domain-Driven Design (DDD)** principles, defining clear Aggregate Roots, Entities, Value Objects, and Invariants.

---

## 2. Comprehensive Entity Specifications (14 Entities & Value Objects)

### 1. `Agent` (Aggregate Root)
- **Purpose**: Represents an autonomous AI agent instance, framework client, or background LLM task worker.
- **Identifiers**: `agentId` (UUID string, e.g. `agt_8f9a2b1c`).
- **Lifecycle States**: `REGISTERED` $\rightarrow$ `ACTIVE` $\rightarrow$ `SUSPENDED` $\rightarrow$ `DECOMMISSIONED`.
- **Relationships**: Owns `AgentSession` histories; associated with `CapabilityGrant` scopes.
- **Invariants**:
  - `agentId`, `name`, `agentType`, and `version` must never be null or blank.
  - A `SUSPENDED` or `DECOMMISSIONED` agent cannot be granted new capability scopes or execute tools.
- **Security Considerations**: Agents must authenticate via OAuth2 JWT bearer tokens matching their registered `agentId`.

---

### 2. `User` (Aggregate Root)
- **Purpose**: Represents the human delegator or enterprise principal on whose behalf the AI agent executes tasks.
- **Identifiers**: `userId` (UUID or Enterprise IdP Subject string, e.g. `usr_992a10b4`).
- **Lifecycle States**: `ACTIVE` $\rightarrow$ `SUSPENDED` $\rightarrow$ `REVOKED`.
- **Relationships**: Delegator for `AgentSession` instances; target for HITL `ApprovalRequest` notifications.
- **Invariants**:
  - `email` must be unique and valid RFC 5322 format.
  - Agents acting on behalf of a `SUSPENDED` user are immediately denied execution access.
- **Security Considerations**: Agent capability scopes can never exceed the delegating user's RBAC enterprise permissions.

---

### 3. `Task` / `TaskContext` (Aggregate Root)
- **Purpose**: Defines the operational scope, assigned goal, sensitivity level, and boundary for an agent execution session.
- **Identifiers**: `taskId` (UUID string, e.g. `tsk_4a2d81f0`).
- **Lifecycle States**: `INITIALIZED` $\rightarrow$ `IN_PROGRESS` $\rightarrow$ `SUSPENDED_FOR_APPROVAL` $\rightarrow$ `COMPLETED` $\rightarrow$ `TERMINATED`.
- **Relationships**: Belongs to an `AgentSession`; bound to one active `CapabilityGrant` and one `Trajectory`.
- **Invariants**:
  - `goalDescription` must be explicitly declared upon initialization.
  - A task cannot transition to `COMPLETED` while there are pending `ApprovalRequest` entries.
- **Security Considerations**: Serves as the primary boundary for dynamic capability scoping and trajectory history sliding windows.

---

### 4. `Capability` / `CapabilityGrant` (Entity)
- **Purpose**: Defines the dynamic, task-bounded least-privilege permission grant assigned to an agent for a specific task window.
- **Identifiers**: `grantId` (UUID string, e.g. `cap_11a8b90c`).
- **Lifecycle States**: `ACTIVE` $\rightarrow$ `EXHAUSTED` $\rightarrow$ `EXPIRED` $\rightarrow$ `REVOKED`.
- **Relationships**: Bound to `(agentId, taskId)`. Contains allowed tool names list.
- **Invariants**:
  - `currentInvocations` must never exceed `maxInvocations`.
  - `expiresAt` must be strictly in the future at time of creation (`expiresAt = createdAt + ttlSeconds`).
- **Security Considerations**: Prevents runaway agent loops and limits tool exposure windows.

---

### 5. `Policy` (Aggregate Root)
- **Purpose**: Represents an enterprise-wide attribute-based access control (ABAC) policy containing executable security rules.
- **Identifiers**: `policyId` (UUID string, e.g. `pol_5531a89f`).
- **Lifecycle States**: `DRAFT` $\rightarrow$ `ACTIVE` $\rightarrow$ `DISABLED`.
- **Relationships**: Contains 1..N `PolicyRule` entries ordered by `priority`.
- **Invariants**:
  - `name` must be unique across the system.
  - Lower `priority` numerical values indicate higher evaluation precedence.
- **Security Considerations**: Changes to active policies require administrative role privileges and emit audit events.

---

### 6. `PolicyRule` (Entity)
- **Purpose**: Specifies individual rule matching criteria (`toolName`, `actionType`), SpEL condition expressions, and evaluation effects.
- **Identifiers**: `ruleId` (UUID string, e.g. `rul_772b190a`).
- **Lifecycle States**: Immutable once compiled into an active `Policy`.
- **Relationships**: Child entity of `Policy`.
- **Invariants**:
  - `effect` must be one of: `ALLOW`, `DENY`, `REQUIRE_HUMAN_APPROVAL`.
  - SpEL expressions (`conditionSpel`) must pass syntactic parsing during policy save.
- **Security Considerations**: SpEL expressions are evaluated in a sandbox context with restricted access to system beans.

---

### 7. `Tool` (Value Object)
- **Purpose**: Defines an enterprise API or system utility accessible to agents (e.g., `SQL_QUERY_TOOL`, `PAYMENT_API`, `HTTP_POST`).
- **Identifiers**: `toolName` (Uppercase string key, e.g. `DATABASE_QUERY_TOOL`).
- **Lifecycle States**: Value Object (Immutable declaration).
- **Relationships**: Target of `PolicyRule` criteria and `CapabilityGrant` whitelists.
- **Invariants**:
  - `toolName` is case-insensitive normalized to uppercase trimmed string.
- **Security Considerations**: Tools tagged as `CRITICAL_SENSITIVITY` require mandatory HITL approval.

---

### 8. `ToolInvocation` (Value Object)
- **Purpose**: Represents a specific runtime request payload submitted by an agent for execution authorization.
- **Identifiers**: `invocationId` (UUID string, e.g. `inv_0029a1fe`).
- **Lifecycle States**: Value Object (Transient request payload).
- **Relationships**: Evaluation target for `AuthorizationEngine`.
- **Invariants**:
  - Contains snapshot of `agentId`, `userId`, `taskId`, `toolName`, `actionType`, and parameter `Map<String, Object>`.
- **Security Considerations**: Parameter map values are validated against JSON schema and size limits.

---

### 9. `AuthorizationDecision` (Value Object)
- **Purpose**: The immutable, explainable result produced by the runtime authorization engine.
- **Identifiers**: Transient Value Object.
- **Lifecycle States**: Immutable.
- **Relationships**: Input to `AuditLedgerService` and `ToolGatewayFacade`.
- **Invariants**:
  - `decision` MUST be exactly one of: `ALLOW`, `DENY`, `REQUIRE_HUMAN_APPROVAL`, `ERROR`.
  - If `decision` is `REQUIRE_HUMAN_APPROVAL`, `approvalRequestId` MUST NOT be null.
- **Security Considerations**: Fail-closed default: Null or malformed decision objects are interpreted as `DENY`.

---

### 10. `RiskAssessment` (Value Object)
- **Purpose**: Aggregates multi-signal risk evaluations ($R_{traj}, R_{llm}$) into a composite risk score and explainable risk vector.
- **Identifiers**: Transient Value Object.
- **Lifecycle States**: Immutable.
- **Relationships**: Contained inside `AuthorizationDecision` details.
- **Invariants**:
  - Composite `riskScore` must be bounded in range $[0.0, 1.0]$.
  - `riskCategory` derived deterministically: $[0.0, 0.3) \rightarrow \text{LOW}$, $[0.3, 0.6) \rightarrow \text{MEDIUM}$, $[0.6, 0.8) \rightarrow \text{HIGH}$, $[0.8, 1.0] \rightarrow \text{CRITICAL}$.
- **Security Considerations**: Clearly distinguishes engineering heuristics from future ML classifier scores.

---

### 11. `Trajectory` (Aggregate Root)
- **Purpose**: Represents the stateful, ordered sequence history of tool invocation events for a specific task context.
- **Identifiers**: `taskId` (Same as associated `Task`).
- **Lifecycle States**: `ACTIVE` (Accumulating events) $\rightarrow$ `ARCHIVED`.
- **Relationships**: Contains ordered collection of `TrajectoryEvent` items (Sliding window size $N=50$).
- **Invariants**:
  - Sequence events are strictly ordered by ascending timestamp.
  - Events belonging to different `taskId` values can never be mixed into the same trajectory.
- **Security Considerations**: State is maintained in Redis for $<5\text{ms}$ retrieval latency with synchronous Postgres persistence.

---

### 12. `RiskEvent` (Value Object)
- **Purpose**: An individual flagged anomaly pattern detected during trajectory graph analysis (e.g. Credential Access $\rightarrow$ Exfiltration).
- **Identifiers**: Transient Value Object.
- **Lifecycle States**: Immutable.
- **Relationships**: Part of `TrajectoryRiskResult`.
- **Invariants**:
  - Contains `patternName`, `severity`, `matchedSequence` tool list, and human-readable explanation.
- **Security Considerations**: Flagged risk events boost composite risk score, triggering HITL gating.

---

### 13. `ApprovalRequest` (Aggregate Root)
- **Purpose**: Manages Human-in-the-Loop (HITL) approval workflows for high-risk or policy-flagged operations.
- **Identifiers**: `approvalId` (String key, e.g. `appr_90a1b2c3`).
- **Lifecycle States**: `PENDING` $\rightarrow$ `APPROVED` | `REJECTED` | `EXPIRED`.
- **Relationships**: Bound to a suspended `ToolInvocation`; generates single-use authorization tokens.
- **Invariants**:
  - `expiresAt` defaults to `createdAt + 15 minutes`.
  - Once `status` transitions out of `PENDING`, decision cannot be modified.
- **Security Considerations**: Callback tokens are SHA-256 hashed in database storage to prevent token theft.

---

### 14. `AuditEvent` / `AuditLedgerEntry` (Aggregate Root)
- **Purpose**: Cryptographically signed, non-repudiable ledger entry recording every authorization evaluation.
- **Identifiers**: `auditId` (Monotonic `BIGSERIAL` sequence) and `entryHash` (SHA-256 Hex Digest).
- **Lifecycle States**: Immutable (Append-only).
- **Relationships**: Published to Apache Kafka topic `agentguard.audit.events`.
- **Invariants**:
  - `entryHash` MUST equal $\text{SHA256}(\text{data} \mathbin{\Vert} \text{previousHash})$.
  - Modifying any historical row invalidates all subsequent hash digests in the ledger.
- **Security Considerations**: Provides compliance auditability (SOC 2, ISO 27001, HIPAA) and tamper evidence.
