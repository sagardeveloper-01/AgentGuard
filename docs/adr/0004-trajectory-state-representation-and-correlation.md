# ADR-0004: Trajectory State Representation and Session Correlation

- **Status**: Accepted
- **Date**: 2026-08-09
- **Deciders**: Lead Architect & Security Engineering Team

---

## 1. Context and Problem Statement

To evaluate trajectory risk ($R_{traj}$), AgentGuard must track an agent's sequence of tool calls across a task lifetime. This requires answering two fundamental questions at runtime under $<15\text{ms}$ latency:

1. *"What has this agent done during the current task?"*
2. *"Does this sequence indicate an emerging security risk?"*

Storing trajectory histories purely in a relational database introduces SQL query latency overhead per request. Storing history purely in memory causes state loss during gateway restarts or horizontal scaling.

---

## 2. Decision Outcome

We decided to implement a **Dual-Layer Stateful Trajectory Architecture**:

### 1. Redis Sliding Window Store (Primary Fast Layer)
- Trajectories are keyed by `trajectory:{taskId}` in Redis as a `LIST` capped at $N=50$ recent tool invocation events.
- Provides sub-millisecond ($<1\text{ms}$) write and sliding-window retrieval for sequence graph analysis.

### 2. PostgreSQL Relational Persistence (Transactional History Layer)
- Trajectory events are synchronously written to PostgreSQL (`trajectory_events`) within the database transaction.
- Serves as the fallback query layer if Redis is offline and provides permanent historical storage for trajectory analytics.

### 3. Correlation Identifiers
- Every trajectory event is tagged with `taskId` (Task Boundary), `agentId`, `userId`, and `X-Correlation-ID`.

---

## 3. Consequences

### Positive
- Sub-millisecond trajectory lookups enable instant sequence pattern evaluation.
- Dual storage ensures zero state loss during gateway restarts or Redis node failover.
- Clean correlation identifiers allow end-to-end tracing across distributed microservices.

### Negative / Trade-offs
- Requires maintaining cache consistency between Redis list and PostgreSQL rows.
- Sliding window size is capped at $N=50$ events (events beyond $N=50$ are archived in Postgres).
