# AgentGuard System Architecture Specification

## 1. Executive Summary & Core Philosophy

**AgentGuard** is a production-grade runtime policy enforcement and trajectory-aware security framework designed to sit between autonomous AI agents and enterprise tools/APIs. Autonomous agents execute complex, multi-step tasks by calling external APIs and internal infrastructure tools. Traditional static Role-Based Access Control (RBAC) fails in this paradigm because:

1. **Context Dependence**: Authorized actions fluctuate dynamically based on the assigned task and human delegator.
2. **Trajectory Sensitivity**: Benign actions (`READ_CONFIG`, `GET_CREDENTIALS`, `HTTP_POST`) become high-risk when chained into dangerous sequence patterns.
3. **Privilege Escalation & Goal Hijacking**: Prompt injection attacks or emergent LLM reasoning loops cause agents to step outside their intended boundaries.
4. **Lack of Auditability**: Standard logs capture tool executions but lack policy execution traces, capability scope snapshots, or sequence risk contexts.

AgentGuard solves these problems as a **Modular Monolith Interception Gateway** operating with **deterministic policy precedence**, **dynamic capability scoping**, **trajectory graph scoring**, **human-in-the-loop safety gating**, and an **immutable cryptographic audit ledger**.

---

## 2. System Architecture & Module Boundaries

AgentGuard is implemented as a Spring Boot 3.3 modular monolith in Java 21 LTS. All 14 modules are isolated by clear package boundaries, internal domain events, and explicit service interfaces to support future microservice extraction.

```
+-------------------------------------------------------------------------------------------------------------------+
|                                            AUTONOMOUS AI AGENT LAYER                                              |
+-------------------------------------------------------------------------------------------------------------------+
                                                          |
                                                          | Intercepted Tool Invocation Request
                                                          v
+-------------------------------------------------------------------------------------------------------------------+
|                                      AGENTGUARD RUNTIME GATEWAY CONTAINER                                         |
|                                                                                                                   |
|  +---------------------------+  +--------------------------+  +--------------------------+  +------------------+  |
|  |     1. Identity Module    |  |     2. Agents Module     |  |     3. Tasks Module      |  | 4. Capabilities  |  |
|  |  Agent/User Auth & JWT    |  | Agent Registry & Status  |  | Task Context & Goal Scope|  | Scope & TTL Check|  |
|  +---------------------------+  +--------------------------+  +--------------------------+  +------------------+  |
|               |                               |                            |                          |           |
|               +-------------------------------+----------------------------+--------------------------+           |
|                                               |                                                                   |
|                                               v                                                                   |
|  +-------------------------------------------------------------------------------------------------------------+  |
|  |                                      5. AUTHORIZATION ENFORCEMENT ENGINE                                    |  |
|  |                                                                                                             |  |
|  |  +-----------------------------+  +------------------------------+  +------------------------------------+  |  |
|  |  |     6. Policies Module      |  |     7. Trajectory Module     |  |         8. Risk Module             |  |  |
|  |  |  Deterministic ABAC / SpEL  |  |  Stateful History & Pattern  |  | Composite Risk Aggregator & Signal |  |  |
|  |  |  Engine (Persisted Rules)   |  |  Sequence Anomaly Detector   |  | Explainability Builder             |  |  |
|  |  +-----------------------------+  +------------------------------+  +------------------------------------+  |  |
|  |                                                                                                             |  |
|  |  +-----------------------------+  +------------------------------+  +------------------------------------+  |  |
|  |  |     9. AI Integration       |  |     10. Approvals Module     |  |     11. Tool Gateway Module        |  |  |
|  |  | Provider-Agnostic LLM       |  | HITL Workflow & Cryptographic|  | Interceptor Facade & Downstream    |  |  |
|  |  | Prompt Injection Assister   |  | Approval Token Validation    |  | Proxy Execution                    |  |  |
|  |  +-----------------------------+  +------------------------------+  +------------------------------------+  |  |
|  +-------------------------------------------------------------------------------------------------------------+  |
|                                               |                                                                   |
|               +-------------------------------+-------------------------------+                                   |
|               v                               v                               v                                   |
|  +--------------------------+   +--------------------------+   +-----------------------------+                    |
|  |     12. Audit Module     |   |    13. Events Module     |   |   14. Observability Module  |                    |
|  | SHA-256 Chained Digest   |   | Kafka Event Publisher    |   | Micrometer, Prometheus,     |                    |
|  | Immutable Ledger         |   | & Stream Management      |   | Grafana, Correlation IDs    |                    |
|  +--------------------------+   +--------------------------+   +-----------------------------+                    |
+-----------------------------------------------|-------------------------------------------------------------------+
                                                v
                              +-----------------------------------+
                              |       DATA & INFRASTRUCTURE       |
                              | - PostgreSQL 16 (Primary DB)      |
                              | - Redis 7 (Trajectory & Locks)    |
                              | - Apache Kafka (SIEM Event Stream)|
                              +-----------------------------------+
```

### Module Responsibilities & Extraction Boundaries

| Module | Package Name | Responsibilities | Service Extraction Interface |
| :--- | :--- | :--- | :--- |
| **Identity** | `com.agentguard.identity` | Parses OAuth2/JWT tokens, manages user/agent claims, validates principal status. | `IdentityService` |
| **Agents** | `com.agentguard.agents` | Manages agent metadata, registration, capabilities, health state. | `AgentRegistryService` |
| **Tasks** | `com.agentguard.tasks` | Stores task context, goal descriptions, sensitivity levels, session lifetimes. | `TaskContextService` |
| **Capabilities** | `com.agentguard.capabilities` | Tracks dynamic capability grants, tool whitelists, TTL expiration, max invocation counters. | `CapabilityScopeService` |
| **Policies** | `com.agentguard.policies` | Stores ABAC policies, compiles SpEL parameter conditions, resolves rule priority. | `PolicyEvaluator` |
| **Authorization** | `com.agentguard.authorization` | Central decision orchestrator executing the 7-step pipeline (`ALLOW`, `DENY`, `REQUIRE_APPROVAL`, `ERROR`). | `AuthorizationEngine` |
| **Risk** | `com.agentguard.risk` | Aggregates multi-signal heuristics ($R_{traj}, R_{llm}$), produces explainable risk vectors. | `RiskAssessmentService` |
| **Trajectory** | `com.agentguard.trajectory` | Maintains stateful action graphs in Redis & Postgres, runs sequence anomaly pattern detectors. | `TrajectoryEngine` |
| **Approvals** | `com.agentguard.approvals` | Manages HITL approval requests, generates single-use cryptographically signed approval tokens. | `ApprovalWorkflowService` |
| **Audit** | `com.agentguard.audit` | Appends non-repudiable audit records with SHA-256 block-linked hash digests. | `AuditLedgerService` |
| **Tool Gateway** | `com.agentguard.toolgateway` | Intercepts tool execution calls, validates parameter JSON schemas, proxies downstream calls. | `ToolGatewayFacade` |
| **Events** | `com.agentguard.events` | Publishes Kafka domain events (`agentguard.audit.events`, `agentguard.approval.requests`). | `DomainEventPublisher` |
| **Observability** | `com.agentguard.observability` | Collects Micrometer metrics, manages MDC correlation IDs, exposes Prometheus endpoints. | `TelemetryService` |
| **AI Integration** | `com.agentguard.ai` | Abstracted LLM provider bridge (Ollama, OpenAI, Mocks) for advisory prompt injection classification. | `LlmSecurityAssister` |

---

## 3. High-Throughput Request Pipeline & Data Flows

```
Agent Request -> [Identity Check] -> [Capability Scope] -> [Deterministic Policy]
                      |                      |                     |
                      v (Invalid)            v (Exceeded)          v (DENY Effect)
                  [ DENY ]               [ DENY ]              [ DENY ]
                                                                   |
                                                                   v (Pass)
                                                       [Trajectory Sequence Analysis]
                                                                   |
                                                                   v
                                                       [LLM Prompt Injection Scan]
                                                                   |
                                                                   v
                                                       [Composite Risk Score Calc]
                                                                   |
                                                 +-----------------+-----------------+
                                                 |                                   |
                                       (Risk < 0.7 & Policy ALLOW)         (Risk >= 0.7 or Policy APPROVAL)
                                                 v                                   v
                                            [ ALLOW ]                     [ REQUIRE_APPROVAL ]
                                                 |                                   |
                                                 +-----------------+-----------------+
                                                                   |
                                                                   v
                                                     [SHA-256 Audit Digest Append]
                                                                   |
                                                                   v
                                                     [Kafka Event Stream Publish]
```

---

## 4. Failure Recovery & Resiliency Design

1. **Redis Cache Failure**: If Redis trajectory cache is unreachable, the system falls back synchronously to PostgreSQL sliding window queries. If both fail, the gateway posture defaults to fail-closed `DENY`.
2. **Kafka Connectivity Outage**: Audit ledger writes to PostgreSQL occur synchronously within the primary transaction. If Kafka is unavailable, audit event publishing buffers in a Postgres transactional outbox table for retry.
3. **Database Disconnection**: Connection pool failures trigger immediate fail-closed `ERROR` responses without executing downstream tool calls.
4. **Idempotency & Replay Protection**: Requests containing `Idempotency-Key` headers check Redis for duplicate submission within a 5-minute window to prevent duplicate tool execution during network retries.

---

## 5. Research Alignment & Empirical Hypotheses

AgentGuard's modular architecture is explicitly designed to empirically evaluate the primary research question:

> *"Can trajectory-aware dynamic authorization reduce unsafe agent actions while preserving legitimate task completion compared with static RBAC?"*

### Experimental Baseline Setup
- **Control Group (Static RBAC)**: Evaluates tool invocations purely on static agent role grants (`AgentRole = DATA_ANALYST` $\rightarrow$ `ALLOW`).
- **Treatment Group (AgentGuard)**: Evaluates tool invocations using Dynamic Capability Grants + SpEL Parameter Constraints + Stateful Trajectory Risk Scoring.
- **Metrics Tracked**:
  1. **Unsafe Action Mitigation Rate ($M_{unsafe}$)**: Percentage of dangerous sequence attacks blocked.
  2. **Legitimate Task Completion Rate ($C_{task}$)**: Percentage of benign task trajectories completed without false-positive blocks.
  3. **Decision Latency Overhead ($\Delta t_{p95}$)**: Target $< 15\text{ms}$ p95.
