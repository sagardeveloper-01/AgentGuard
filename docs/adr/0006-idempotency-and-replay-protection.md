# ADR-0006: Idempotency Key Processing and Replay Protection

- **Status**: Accepted
- **Date**: 2026-08-09
- **Deciders**: Lead Architect & Security Engineering Team

---

## 1. Context and Problem Statement

Autonomous agents interact over network connections where retries, timeouts, and duplicate event emissions occur frequently. Re-submitting an authorization request for a state-mutating tool (e.g. `PAYMENT_API.TRANSFER` or `K8S.DELETE_POD`) can result in duplicate downstream tool executions if the gateway re-evaluates and re-authorizes duplicate requests.

---

## 2. Decision Outcome

We decided to implement mandatory **Idempotency Key Processing** in the interception gateway:

1. **`Idempotency-Key` Header**: Clients or tool proxies must include an `Idempotency-Key: <UUID>` header on state-mutating requests (`POST /api/v1/enforce`).
2. **Redis Idempotency Store**: The gateway stores `idempotency:{key}` in Redis with a 300-second TTL containing the initial `EnforcementResponse`.
3. **Duplicate Request Handling**: If a request with a matching `Idempotency-Key` arrives within the 300-second window, the gateway returns the cached `EnforcementResponse` instantly without re-running policy, capability, trajectory, or audit evaluation.

---

## 3. Consequences

### Positive
- Prevents duplicate execution of high-value or destructive tool calls caused by network retries.
- Reduces gateway evaluation load during client retry bursts.

### Negative / Trade-offs
- Clients must generate unique, collision-free UUIDs for distinct tool invocations.
- Cached responses expire after 300 seconds; retries beyond 300 seconds are treated as new requests.
