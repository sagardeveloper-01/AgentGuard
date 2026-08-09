# AgentGuard Security & Authorization Model

## 1. Security Philosophy: Zero-Trust for AI Agents

AgentGuard operates under a **Zero-Trust Posture for Autonomous AI Agents**. Autonomous AI agents operate with LLMs that are non-deterministic, susceptible to prompt injection, prone to reasoning drift, and capable of attempting privilege escalation.

### Fundamental Security Principles
1. **Deterministic Authority Superiority**: Security-critical decisions (`ALLOW`, `DENY`, `REQUIRE_HUMAN_APPROVAL`) are strictly evaluated by deterministic engines (Persisted ABAC Policy Rules + Dynamic Capability Grants + Trajectory Graph Analysis). LLMs provide semantic assistance (prompt injection classification, intent anomaly scoring) but can NEVER unilaterally authorize high-risk actions or bypass policies.
2. **Fail-Closed Default Posture**: Any uncaught exception, timeout, database connectivity loss, or ambiguous evaluation state defaults to an immediate `DENY` decision.
3. **Dynamic Least Privilege**: Permissions are strictly scoped to the active `TaskContext` with explicit time-to-live (TTL) and maximum invocation counters. Static global admin tokens for agents are strictly forbidden.
4. **Non-Repudiable Cryptographic Audit**: All security decisions are appended to a tamper-evident audit ledger using SHA-256 block hash digest chaining.

---

## 2. Identity & Delegation Architecture

```
+---------------------------+             +---------------------------+
|    Human User Principal   |  Delegates  |    Autonomous AI Agent    |
| (OAuth2 OIDC JWT Subject) |  =========> |    (Registered Agent ID)  |
+---------------------------+             +---------------------------+
              |                                         |
              +-------------------+---------------------+
                                  |
                                  v
                   +-----------------------------+
                   |     Task Context Session    |
                   |   (Bounded Operational Scope|
                   |    & Capability Grant)      |
                   +-----------------------------+
```

### A. Dual Identity Context
Every tool invocation evaluation request must contain dual identity claims:
- **Agent Identity (`agentId`)**: Verified via OAuth2 client credentials or signed JWT bearer token (`sub` / `client_id`).
- **User Identity (`userId`)**: Verified via user delegation token or enterprise OIDC claim representing the human delegator.

### B. Agent-to-User Delegation Bounds
An agent can **never** execute an action that exceeds the delegating user's RBAC enterprise permissions. The effective permission set is defined by the intersection of capabilities:

$$\text{EffectivePermissions} = \text{UserRBACPermissions} \cap \text{AgentTaskCapabilityGrant}$$

---

## 3. Dynamic Capability Scoping & Expiration Model

Capabilities are dynamically granted per `TaskContext` session rather than assigned permanently to agents.

### Grant Parameters
- `allowedTools`: JSON list of allowed tool names (e.g. `["READ_DB", "HTTP_GET"]`). Wildcards (`*`) are flagged for standard tasks.
- `maxInvocations`: Maximum total tool invocations permitted for the duration of the task scope (default: 100).
- `ttlSeconds`: Hard time-to-live window in seconds (default: 3600s).
- `expiresAt`: Absolute UTC timestamp after which the grant transitions to `EXPIRED`.

### Validation State Flow
```
[Invocation Request] -> [Check Expiration (now < expiresAt)] --(Expired)--> [ DENY (EXPIRED_GRANT) ]
                                |
                             (Valid)
                                v
                        [Check Invocation Count (current < max)] --(Exceeded)--> [ DENY (MAX_INVOCATIONS_EXCEEDED) ]
                                |
                             (Valid)
                                v
                        [Check Allowed Tools List] --(Not Allowed)--> [ DENY (TOOL_NOT_GRANTED) ]
                                |
                             (Valid)
                                v
                        [Increment Invocation Count & Proceed]
```

---

## 4. Policy Engine & Deny-Overrides Precedence

Persisted policies (`PolicyEntity`) contain sets of rules (`PolicyRuleEntity`) evaluated in strict priority order.

### Evaluation Precedence Rules
1. **Capability Scope Superiority**: If the requested tool is not in the active `CapabilityGrant`, the request is denied immediately before policy evaluation.
2. **Deny-Overrides Behavior**: Within policy rule evaluation, if ANY matching rule returns a `DENY` effect, the overall policy decision evaluates immediately to `DENY`.
3. **Priority Ordering**: Policies are evaluated in ascending order of `priority` numerical value (Priority 1 is evaluated before Priority 100).
4. **Require-Approval Elevation**: If any rule evaluates to `REQUIRE_HUMAN_APPROVAL`, decision elevates to `REQUIRE_HUMAN_APPROVAL` unless overridden by a `DENY` rule.
5. **Default Fallback**: If no rules match and capability check passed, decision defaults to `ALLOW`.

---

## 5. Human-in-the-Loop (HITL) Safety Workflow

For high-risk operations or elevated composite risk ($R_{total} \ge 0.7$), AgentGuard suspends execution and initiates a HITL approval workflow.

```
[Tool Request] -> [High Risk / Policy Hit] -> [Generate ApprovalRequest & Signed Token]
                                                             |
                                                             v
                                            [Return REQUIRE_HUMAN_APPROVAL]
                                                             |
                                                             v
                                          [Notify Approver via Webhook / Kafka]
                                                             |
                                                             v
                                     [Approver submits callback POST /api/v1/approval/callback]
                                                             |
                                           +-----------------+-----------------+
                                           |                                   |
                                      (Approved)                          (Rejected)
                                           v                                   v
                                [Token Status APPROVED]             [Token Status REJECTED]
                                           |                                   |
                                           v                                   v
                                [Proceed to Tool Execution]         [Block Execution Permanent]
```

### Approval Token Security Specifications
- **Single-Use**: Tokens transition to `APPROVED` or `REJECTED` state upon submission and cannot be re-used.
- **Short TTL**: Tokens expire automatically after 15 minutes (`expiresAt = createdAt + 900s`).
- **Storage Hashing**: Raw tokens are returned to the approver; database stores SHA-256 token hash (`tokenHash`).

---

## 6. Cryptographic Immutable Audit Ledger

Every authorization evaluation (whether `ALLOW`, `DENY`, `REQUIRE_HUMAN_APPROVAL`, or `ERROR`) is recorded in `audit_ledger_entries`.

### SHA-256 Hash Digest Chaining Formula

$$H_n = \text{SHA-256}\left(\text{auditId}_n \parallel \text{timestamp}_n \parallel \text{agentId}_n \parallel \text{userId}_n \parallel \text{taskId}_n \parallel \text{toolName}_n \parallel \text{actionType}_n \parallel \text{decision}_n \parallel \text{riskScore}_n \parallel H_{n-1}\right)$$

Where $H_{-1} = \text{0x0000...0000}$ (Genesis Hash).

This block-linked digest structure guarantees that any retroactive database modification (ALTER, UPDATE, DELETE) breaks the cryptographic chain and is immediately flagged by compliance verifiers.
