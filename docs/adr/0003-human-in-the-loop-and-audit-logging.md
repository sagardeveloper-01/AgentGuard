# ADR-0003: Human-in-the-Loop Approval Workflows and Cryptographic Immutable Audit Ledger

- **Status**: Accepted
- **Date**: 2026-08-09
- **Deciders**: Lead Architect & Security Engineering Team

---

## 1. Context and Problem Statement

High-risk actions executed by autonomous agents (e.g. wire transfers > $5000, production database schema alterations, mass email dispatches) require human oversight before execution. Furthermore, enterprise security compliance (SOC 2, ISO 27001, HIPAA) requires complete, non-repudiable audit trails of all agent actions, evaluation logic, and human approval events.

Traditional database logging is vulnerable to retroactive modification, deletion, or log truncation.

---

## 2. Decision Outcome

We implemented a two-part safety and compliance architecture:

### 1. Human-in-the-Loop (HITL) Workflow Engine
- When an action triggers policy threshold rules or elevated trajectory risk ($R_{\text{total}} \ge \text{Threshold}_{\text{HITL}}$), AgentGuard suspends the execution and returns `REQUIRE_HUMAN_APPROVAL` with a unique `approvalRequestId`.
- Generates a cryptographically signed HMAC-SHA256 / RSA time-bound token (TTL: 15 minutes default).
- Dispatches approval webhooks / events over Kafka (`agentguard.approval.requests`).
- Approvers submit signed authorization tokens via `POST /api/v1/approval/callback`.

### 2. Cryptographic Block-Linked Immutable Audit Ledger
- Audit entries in PostgreSQL (`audit_ledger_entries`) are chained using SHA-256 block hashes:
  $$H_n = \text{SHA-256}\left(\text{id} \parallel \text{timestamp} \parallel \text{agentId} \parallel \text{taskId} \parallel \text{toolName} \parallel \text{decision} \parallel H_{n-1}\right)$$
- Any database tampering breaks the hash chain and is flagged by automatic audit verification background checks.
- Audit entries are published to Apache Kafka topic `agentguard.audit.events` for real-time SIEM / SOC ingestion.

---

## 3. Consequences

### Positive
- Enforces strict human governance for dangerous operations without stopping benign automated tasks.
- Cryptographically guarantees audit trail integrity and non-repudiation.
- Real-time event streaming over Kafka enables external SIEM integration.

### Negative / Trade-offs
- Suspended HITL requests require client polling or WebSocket connection until human approver responds.
- Cryptographic hash chaining requires sequential lock synchronization during write-appends into `audit_ledger_entries`.
