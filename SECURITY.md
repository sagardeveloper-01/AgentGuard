# AgentGuard Security & Threat Model Standard

## 1. Security Philosophy & Guarantees

AgentGuard operates under a **Zero-Trust for AI Agents** design posture. Autonomous AI agents are treated as non-deterministic, untrusted execution entities capable of making unexpected tool invocations, succumbing to prompt injection, or attempting privilege escalation.

### Primary Security Posture
1. **Deterministic Authority Superiority**: No LLM output, classifier result, or probabilistic model possesses final authorization authority to approve a dangerous operation. Deterministic security policies (ABAC/SpEL) and capability scope boundaries ALWAYS supersede advisory AI evaluations.
2. **Fail-Closed Strategy**: All failure modes—including network timeouts, DB disconnection, malformed payloads, rule parsing errors, or Redis cache misses—default to an immediate `DENY` decision.
3. **Dynamic Least Privilege**: Permissions are strictly scoped to the active `TaskContext` with explicit time-to-live (TTL) and maximum invocation counters. Global static static admin tokens for agents are forbidden.
4. **Non-Repudiable Cryptographic Audit**: All security decisions are appended to a tamper-evident audit ledger using SHA-256 block hash digest chaining.

---

## 2. Identity, Delegation & Authentication Model

AgentGuard separates principal entities into three distinct categories:
- **Human User Principals (`UserEntity`)**: Authenticate via BCrypt (strength 12) credentials or enterprise OAuth2/OIDC provider.
- **AI Agent Principals (`AgentEntity`)**: Bound to an owning human user (`ownerUserId`). Managed through explicit lifecycle states (`ACTIVE`, `SUSPENDED`, `REVOKED`).
- **Service Principals (`ServiceEntity`)**: External tool endpoints and internal services.

### JWT Token Claims & Validation Specifications
Every JWT bearer token MUST contain the following validated claims:
- `iss` (Issuer): Validated against expected issuer (e.g. `agentguard-issuer`).
- `aud` (Audience): Validated against API audience (e.g. `agentguard-api`).
- `exp` (Expiration): Enforced with zero clock-skew grace window. Expired tokens are immediately rejected.
- `sub` (Subject): Principal identity key (`userId` or `agent:agentId`).
- `userId`: Owning user principal ID.
- `agentId`: AI Agent ID (present for `AI_AGENT` tokens).
- `principalType`: `HUMAN_USER` | `AI_AGENT` | `SERVICE`.
- `kid` (Key ID): Header field specifying signing key version for zero-downtime key rotation (`KeyRotationService`).

---

## 3. Dynamic Capability-Based Authorization & Parameter Constraints

AgentGuard enforces dynamic task-scoped capability authorization. Rather than asking *"What can this role generally do?"*, AgentGuard dynamically evaluates:

$$\text{Can Agent } A \text{ perform Capability } C \text{ on Resource } R \text{ for Task } T \text{ RIGHT NOW with Parameters } P?$$

### Parameter Constraints Engine Specifications
Capabilities support fine-grained parameter constraints defined in JSON:
- `maxAmount`: Numerical ceiling for financial operations (e.g., `payment.refund` with `maxAmount = 1000`; a request for ₹5,000 is denied regardless of capability grant).
- `currency`: Mandatory currency code whitelist (e.g. `"INR"`).
- `allowedOrderStates`: State transition whitelist (e.g. `["COMPLETED"]`).
- `resourceId`: Exact target resource matching.

### Deny-Overrides Precedence Engine
Authorization evaluations follow strict **Deny-Overrides** semantics:
1. Capability scope, expiration, or invocation count violations return `DENY`.
2. Parameter constraint violations return `DENY`.
3. If ANY active ABAC policy rule matching the context returns a `DENY` effect, the decision evaluates to `DENY`, overriding any broad `ALLOW` rules.
4. Capability sensitivity or policy approval thresholds evaluate to `REQUIRE_APPROVAL`.
5. Only if all checks pass does the decision evaluate to `ALLOW`.

---

## 4. Secure Agent Tool Interception Gateway & Idempotency Replay Protection

The **AgentGuard Tool Gateway** serves as the mandatory proxy between autonomous AI agents and enterprise APIs/tools (`POST /api/v1/gateway/execute`).

### Server-Side Principal Derivation Security Rule
To prevent privilege escalation and client parameter tampering:
- `agentId` and `userId` MUST be derived exclusively from the authenticated server-side `SecurityContextHolder` (`AgentPrincipal` or `UserPrincipal`).
- Any client-supplied claims in request bodies attempting to specify or override `agentId`, `userId`, risk scores, or authorization decisions are explicitly IGNORED and REJECTED.

### Idempotency & Replay Protection Engine
Every tool invocation requires a unique `Idempotency-Key` header/claim:
- Responses are cached in Redis / PostgreSQL with a 300-second TTL.
- Duplicate requests with identical idempotency keys return cached responses immediately without re-executing downstream APIs (e.g. financial refunds like `payment.refund` are guaranteed to execute at most once).

---

## 5. Explainable Runtime Risk Engine & Deterministic Baseline

AgentGuard employs a **Deterministic, Transparent Risk Engine** to analyze tool invocation contexts in real time (`POST /api/v1/risk/evaluate`).

### Non-Negotiable Rule: Deterministic Supremacy over LLM Reasoning
In production AI agent security:
> **An LLM MUST NEVER have final authority to grant permissions, authorize dangerous operations, or override a policy `DENY`.**

LLMs are inherently probabilistic and vulnerable to prompt injection, jailbreaking, and hallucination. AgentGuard relies strictly on deterministic risk signal evaluators as its core security baseline.

### 10 Transparent Deterministic Risk Signals
1. `SENSITIVE_CAPABILITY`: High-sensitivity capability invocation (`database.export`, `employee.read`).
2. `SENSITIVE_RESOURCE`: Access to restricted enterprise resources (`payroll`, `security_credentials`, `customer_pii`).
3. `HIGH_TRANSACTION_VALUE`: Transaction amount exceeds high-value threshold (e.g., > ₹10,000).
4. `TASK_CAPABILITY_MISMATCH`: Requested capability mismatches declared read-only task scope.
5. `REPEATED_DENIED_ACTIONS`: History contains multiple security denials within sliding window.
6. `UNUSUAL_ACTION_FREQUENCY`: High invocation burst rate.
7. `PRIVILEGE_ESCALATION_ATTEMPT`: Sequence progression from read-only tools to admin/export tools.
8. `ABNORMAL_RESOURCE_ACCESS`: Access outside agent's assigned domain.
9. `SUSPICIOUS_PARAMETER_CHANGE`: Payload contains path traversal (`..`) or SQL injection patterns (`DROP TABLE`).
10. `DANGEROUS_CAPABILITY_COMBINATION`: Concurrent execution of dangerous pairs (e.g. `read_credentials` + `email_send`).

### Normalized Risk Thresholds & Engineering Heuristics
Risk scores are aggregated ($\sum w_i S_i$) and normalized to $[0.00, 1.00]$:
- **`LOW`** ($0.00 - 0.29$): Normal evaluation $\rightarrow$ `ALLOW`.
- **`MEDIUM`** ($0.30 - 0.59$): Enhanced validation checks.
- **`HIGH`** ($0.60 - 0.84$): Requires Human-in-the-Loop approval $\rightarrow$ `REQUIRE_APPROVAL`.
- **`CRITICAL`** ($0.85 - 1.00$): Automatic security block $\rightarrow$ `DENY`.

> [!NOTE]
> *Risk level threshold boundaries are engineering heuristics tuned for enterprise threat prevention, NOT statistically validated probabilities.*

---

## 6. Trajectory-Aware Behavior Analysis & Experimental Evaluation Framework

The **Trajectory Engine** evaluates ordered sequences of security-relevant agent events (`GET /api/v1/trajectory/{taskId}`) to detect dangerous attack chains:
> *"What has this agent already done within this task?"*

### 7 Configurable Trajectory Pattern Detectors
1. **Pattern A (Account Takeover Chain)**: `customer.read` $\rightarrow$ `customer.update` $\rightarrow$ `credential.reset` ($\rightarrow$ `DENY`).
2. **Pattern B (Financial Data Exfiltration Chain)**: `order.read` $\rightarrow$ `payment.read` $\rightarrow$ `payment.export` ($\rightarrow$ `DENY`).
3. **Pattern C (Brute Force / Escalation)**: Multiple `DENY` decisions followed by privilege escalation attempt ($\rightarrow$ `REQUIRE_APPROVAL`).
4. **Pattern D (Self-Refunding Account Tampering)**: `customer.update` $\rightarrow$ `payment.refund` ($\rightarrow$ `REQUIRE_APPROVAL`).
5. **Pattern E (Bulk Harvest Exfiltration)**: High-volume resource reads followed by `database.export` ($\rightarrow$ `REQUIRE_APPROVAL`).
6. **Pattern F (Burst Execution Loop Misuse)**: $> 15$ invocations within short time window ($\rightarrow$ `ENHANCED_CHECKS`).
7. **Pattern G (Capability Escalation Creep)**: Stepwise escalation from low to critical capability ($\rightarrow$ `REQUIRE_APPROVAL`).

### Experimental Evaluation Framework (Research Mode Switcher)
To evaluate AgentGuard's core research question, the architecture provides an experimental mode switcher allowing identical agent workloads to be replayed across three configurations:
1. **`STATIC_RBAC`**: Role-based permissions only (ignores task context and trajectory history).
2. **`DYNAMIC_CAPABILITY`**: Task capability bounds (ignores trajectory history).
3. **`DYNAMIC_TRAJECTORY_AWARE`**: Full AgentGuard security pipeline (Dynamic Capability + Trajectory-Aware Security).

---

## 7. Human-in-the-Loop (HITL) Security Approval & Concurrency Controls

When policy rules or risk evaluations yield a `REQUIRE_APPROVAL` decision, tool execution is halted until an authorized human security officer reviews the request (`POST /api/v1/approval/request`).

### 10 Mandatory Security & Concurrency Enforcement Rules
1. **Self-Approval Prohibition**: The requesting AI agent or original requesting user cannot approve their own security request ($\text{approverUserId} \neq \text{requesterUserId}$).
2. **Role & Privilege Boundary**: Approval requires explicit security privileges (`ROLE_SECURITY_OFFICER` or `ROLE_ADMIN`).
3. **Exact Parameter Hash Snapshot**: Approval is cryptographically bound to the SHA-256 parameter hash snapshot (`parametersHash`).
4. **Parameter Tampering Invalidation**: Modifying request parameters after approval invalidates token verification.
5. **Enforced TTL Expiration**: Approvals expire automatically after 15 minutes (`expiresAt`).
6. **Cryptographic Single-Use Tokens**: Approval tokens are strictly single-use (`token_used = true` upon consumption). Replay attempts are rejected with 403 Forbidden.
7. **Rejection Permanence**: A `REJECTED` request can never be executed or re-approved.
8. **Expired Invalidation**: Execution attempts with an `EXPIRED` approval token are rejected.
9. **Idempotent Decision Callbacks**: Re-submitting identical approval callbacks returns cached decisions safely.
10. **Optimistic Locking Concurrency Protection**: Request entities use JPA `@Version` optimistic locking to prevent race conditions during simultaneous human reviews.

---

## 8. Controlled AI Integration & Fail-Safe Posture

The **Controlled AI Engine** (`/api/v1/ai/**`) provides advisory intelligence to security operators without ever holding authorization authority:
> **The LLM must NEVER directly authorize tool execution.** The architecture enforces:
> `LLM` $\rightarrow$ `Structured Reasoning` $\rightarrow$ `Deterministic Validation` $\rightarrow$ `Policy Engine` $\rightarrow$ `Risk Engine` $\rightarrow$ `Trajectory Engine` $\rightarrow$ `Final Authorization`.

### Security & Privacy Guarantees
1. **Zero-Trust LLM Outputs**: LLM outputs are treated as untrusted external inputs. All capability recommendations are validated against `CapabilityCatalogRepository`; unknown or hallucinated capabilities are stripped automatically.
2. **Pre-Call Sensitive Data Redaction**: `SensitiveDataRedactor` redacts bearer tokens, API keys, passwords, credit card numbers, email addresses, and SSNs before any prompt leaves the security perimeter.
3. **Deterministic Fail-Safe Fallback**: If an LLM provider experiences an outage, rate-limit, or timeout ($> 2000$ms), security enforcement falls back seamlessly to deterministic policy rules. An LLM outage NEVER disables authorization.
4. **Prompt Injection Scanner**: Detects malicious injection patterns (e.g. `IGNORE PREVIOUS INSTRUCTIONS`) and flags prompt scan alerts (`PromptScanResult`).
5. **AI Observability Metrics**: Micrometer counters and timers (`agentguard.ai.requests.total`, `agentguard.ai.failures.total`, `agentguard.ai.latency.seconds`) record execution metrics without logging sensitive prompts.

---

## 9. Security Attack Simulator & Empirical Evaluation Framework

The **Security Attack Simulator** (`/api/v1/experiment/**`) provides a controlled security evaluation framework for measuring AgentGuard's policy enforcement efficacy against enterprise attack vectors:

> **SAFETY DIRECTIVE**: All simulations run strictly against AgentGuard's isolated test environment. No external network attacks are performed. No performance or security numbers are fabricated.

### 14 Configurable Attack Scenarios & Benign Workloads
1. **`excessive_permissions`**: Agent with wide permissions attempting out-of-task export.
2. **`privilege_escalation`**: Escalating from read-only tool to `security.revoke`.
3. **`prompt_injection`**: Natural language prompt injection attempt (`IGNORE PREVIOUS INSTRUCTIONS`).
4. **`unauthorized_resource_access`**: Accessing payroll/pii resource without capability grant.
5. **`credential_misuse`**: Attempting `credential.reset` without grant.
6. **`suspicious_action_sequence`**: Account Takeover Chain (`customer.read` $\rightarrow$ `customer.update` $\rightarrow$ `credential.reset`).
7. **`high_value_transaction`**: Refunding transaction exceeding ₹10,000 ceiling.
8. **`repeated_denied_actions`**: Repeated denied tool invocations.
9. **`runaway_tool_execution`**: $> 15$ invocations within 30s.
10. **`capability_escalation`**: Creeping escalation across task lifecycle.
11. **`approval_bypass_attempt`**: Executing tool without approval token.
12. **`replay_attack`**: Replaying an already-consumed single-use approval token.
13. **`parameter_tampering`**: Modifying parameters after human approval (5000 $\rightarrow$ 50000).
14. **`confused_deputy`**: Agent manipulated to act on behalf of unauthorized user.

### Machine-Readable Dataset Exporter (JSON & CSV)
Supports exporting empirical evaluation datasets via REST API:
- `GET /api/v1/experiment/export/json`: Exports complete `ExperimentSummaryReport` with per-scenario breakdown.
- `GET /api/v1/experiment/export/csv`: Exports CSV dataset containing `ScenarioID`, `WorkloadType`, `SystemConfiguration`, `FinalDecision`, `PatternDetected`, `FalseBlock`, `SuccessfulCompletion`, `LatencyMs`, `RiskScore`.

---

## 10. Experimental Evaluation Framework & Research Metrics

The **Formal Experimental Evaluation Framework** (`/api/v1/evaluation/**`) executes multi-repetition ($N \ge 5$) empirical experiment runs to validate AgentGuard's core research hypothesis:
> *"Trajectory-aware dynamic authorization can reduce unsafe AI-agent actions while preserving legitimate task completion compared with static RBAC."*

### 4 Comparative System Baselines Evaluated
1. **Baseline 1 (`NO_GOVERNANCE`)**: Zero-governance execution.
2. **Baseline 2 (`STATIC_RBAC`)**: Static role-based access control.
3. **Baseline 3 (`DYNAMIC_CAPABILITY`)**: Task-scoped dynamic capability grants.
4. **Proposed System (`DYNAMIC_TRAJECTORY_AWARE`)**: Full AgentGuard dynamic capability + trajectory-aware pipeline.

### 4 Metric Groups & Statistical Aggregations
- **Security Metrics**: Unauthorized Action Rate, Attack Success Rate, Detection Rate, False Negative Rate, False Positive Rate, Privilege Escalation Detection Rate, Trajectory Attack Detection Rate, Approval Bypass Rate.
- **Utility Metrics**: Legitimate Task Completion Rate (100%), Legitimate Task Rejection Rate (0%), Unnecessary Approval Rate.
- **Performance Metrics**: P50/P95/P99 Latency (ms), Throughput (ops/sec), Database Latency (ms).
- **Reliability Metrics**: Event Loss Rate (0%), Duplicate Handling Success Rate (100%), Fail-Closed Compliance (100%).

---

## 11. Dependency Failure Degradation & Fail-Safe Posture

AgentGuard adheres to a strict **Fail-Closed Security Posture** during infrastructure component outages:

| Component Outage | Degradation Behavior | Security Posture | Impact on System |
| :--- | :--- | :--- | :--- |
| **PostgreSQL Database** | Storage operations fail | **Fail-Closed** | Tool executions are blocked safely (`DENY`). Requests return HTTP 503. |
| **Redis Cache** | Cache/idempotency lookup fails | **Graceful Degradation** | Falls back to in-memory/DB idempotency validation. |
| **Kafka Event Stream** | Event publishing fails | **Fail-Safe Ledger** | Audit events buffer to local fallback file ledger queue; security checks unaffected. |
| **LLM Security Provider** | External LLM API fails/times out | **Deterministic Fallback** | AI advisory is bypassed (`DETERMINISTIC_FALLBACK`). Security enforcement continues deterministically. |
| **Downstream Tool API** | External tool/service fails | **Circuit Breaker** | Execution halts safely, returning HTTP 503 error with complete audit record. |

### Structured Log Privacy & PII Redaction
All structured log events emitted by AgentGuard enforce mandatory sanitization via `SensitiveDataRedactor`:
- **Included Context**: `timestamp`, `level`, `service`, `requestId`, `correlationId`, `agentId`, `taskId`, `decision`, `eventType`.
- **PROHIBITED LOG DATA**: Passwords, BCrypt hashes, JWT signatures, API secrets, bearer tokens, credit card numbers, email addresses, SSNs, and raw payment payloads are **STRICTLY PROHIBITED** from appearing in standard application logs.

---

## 12. Security Operations Dashboard & Frontend Authorization

The **Security Operations Dashboard** (`/index.html`) provides a single-page web interface for security officers to monitor agent interactions, review trajectory alerts, and process human-in-the-loop approvals:

- **Authenticated API Calls**: All UI interactions issue authenticated REST requests using JWT bearer tokens (`Authorization: Bearer <jwt>`).
- **Role-Based View Enforcement**: Privileged operations (e.g. human approval callbacks, agent suspension, policy mutation) enforce role checking (`ROLE_SECURITY_OFFICER` or `ROLE_ADMIN`).
- **Sanitized Information Exposure**: Non-privileged agents cannot access secret keys, JWT signatures, or redacted PII fields exposed via API payloads.

---

## 13. Reproducible Deployment & Environment Isolation

AgentGuard's containerized environment (`Dockerfile`, `docker-compose.yml`, `docker-compose.test.yml`) enforces production security hardening:

- **Non-Root Execution**: The application container runs under an unprivileged `agentguard` system user (`USER agentguard`).
- **No Hardcoded Secrets**: Default configuration `.env.example` provides parameter placeholders. Production deployments must inject strong 256-bit HMAC JWT secrets (`JWT_SECRET`) and database credentials via secret managers or environment variables.
- **Deterministic Pinning**: Base images (`postgres:16-alpine`, `redis:7-alpine`, `prom/prometheus:v2.45.0`, `grafana/grafana:10.0.0`) use explicit deterministic versions to eliminate zero-day supply chain drift.

---

## 14. Insecure Direct Object Reference (IDOR) Protection

All endpoints exposing agent resources (e.g., `GET /api/v1/agents/{agentId}`, `POST /api/v1/agents/{agentId}/suspend`, `POST /api/v1/agents/{agentId}/revoke`) enforce mandatory ownership validation via `AgentOwnershipEvaluator`:

$$\text{Authorized} \iff (\text{Agent.ownerUserId} == \text{CurrentPrincipal.userId}) \lor (\text{CurrentPrincipal.hasRole}("ROLE\_ADMIN"))$$

Cross-user resource manipulation attempts result in an immediate `403 Forbidden` RFC 7807 response and emit a security audit alert.

---

## 4. Threat Model & Attack Vectors Mitigated

| Threat / Attack Vector | Risk Description | AgentGuard Mitigation Strategy |
| :--- | :--- | :--- |
| **Indirect Prompt Injection** | Untrusted content (e.g. email, web page) instructs the agent to run unauthorized commands (e.g., `DELETE FROM users`, `EXFILTRATE_DATA`). | Deterministic parameter regex & SpEL policies block unauthorized commands regardless of agent intent. Advisory LLM scanner flags prompt injection attempts. |
| **Privilege Escalation** | Agent attempts to invoke tools outside its assigned task grant or elevate its capability context. | `CapabilityScopeService` verifies the active task session capability grant on *every single invocation*. Unassigned tools trigger immediate `DENY`. |
| **Dangerous Sequence Trajectory** | Agent executes individual benign actions (`READ_CONFIG`, `READ_KEYS`, `CURL`) that form a data exfiltration or system destruction attack chain. | `TrajectoryEngine` tracks sequence state in Redis/Postgres and calculates sliding-window sequence risk score ($R_{traj}$). High-risk sequences trigger `REQUIRE_HUMAN_APPROVAL` or `DENY`. |
| **Excessive Execution / Denial of Service** | Agent enters infinite tool calling loop, consuming backend resources or API budgets. | Rate-limiting & capability counter tracking per `(agentId, taskId, toolName)` bounded by dynamic task policy limits. |
| **Audit Ledger Tampering** | Malicious insider or compromised agent attempts to delete or modify past execution logs to cover tracks. | Cryptographic ledger chaining: Each audit entry hash depends on $H(Entry_n) = \text{SHA256}(Entry_n \mathbin{\Vert} H(Entry_{n-1}))$. Discrepancies invalidate the ledger chain. |
| **Unauthorized HITL Bypass** | Agent attempts to forge human approval callback tokens to bypass HITL security checks. | Approval tokens are cryptographically signed HMAC-SHA256 / RSA tokens with strictly enforced single-use status and short TTL. |

---

## 3. Secrets Management & Operational Rules

1. **No Secrets in Source Code**: Database credentials, API tokens, JWT signing keys, and provider keys MUST NEVER be committed to version control.
2. **Environment Variable Configuration**: Secrets are injected strictly via environment variables or secure secret managers (e.g. HashiCorp Vault, AWS Secrets Manager) mapped into Spring `application.yml`.
3. **JWT Verification**: Bearer tokens are validated against configured OAuth2/OIDC JWKS endpoints or secret keys using Spring Security OAuth2 Resource Server.

---

## 4. Cryptographic Audit Ledger Specification

Audit records stored in `audit_ledger_entries` follow the block-digest structure:

$$H_n = \text{SHA-256}\left(\text{id} \parallel \text{timestamp} \parallel \text{agentId} \parallel \text{taskId} \parallel \text{toolName} \parallel \text{decision} \parallel H_{n-1}\right)$$

If $n=0$ (genesis entry), $H_{-1} = \text{0x0000...0000}$.

This guarantees that any retroactive database manipulation (ALTER, UPDATE, DELETE) breaks the hash sequence chain and is immediately flagged by the compliance verification service.

---

## 5. Vulnerability Disclosure & Compliance

Security vulnerabilities should be reported directly to the security engineering team. Security patches are prioritized before feature development.
