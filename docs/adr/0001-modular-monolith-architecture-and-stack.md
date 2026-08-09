# ADR-0001: Modular Monolith Architecture and Primary Technology Stack

- **Status**: Accepted
- **Date**: 2026-08-09
- **Deciders**: Lead Architect & Security Engineering Team

---

## 1. Context and Problem Statement

AgentGuard requires high performance, strict data consistency, complex state management, and clear boundaries between domain modules (Identity, Policy, Trajectory, LLM Advisory, Enforcement, Approval, Audit).

A microservice architecture introduces significant network latency, distributed transaction complexity, deployment overhead, and failure surface areas—which are particularly problematic for a runtime security gateway where decision latencies must be under 15ms. Conversely, a monolithic architecture without strict boundaries leads to spaghetti dependencies and untestable code.

---

## 2. Decision Outcome

We decided to adopt a **Modular Monolith Architecture** using **Java 21 LTS**, **Spring Boot 3.3.x**, **PostgreSQL 16**, **Redis 7**, **Apache Kafka**, and **Maven**.

### Key Architectural Choices

1. **Java 21 LTS & Virtual Threads (Loom)**: Provides lightweight thread-per-request concurrency for the enforcement gateway without reactive callback hell.
2. **Spring Boot 3.3.x & Spring Security**: Provides robust enterprise integration, OAuth2/OIDC JWT authorization context, and standard dependency injection.
3. **Modular Monolith Packages**: Domain boundaries (`identity`, `policy`, `trajectory`, `llm`, `enforcement`, `approval`, `audit`) are enforced at the Java package level. Direct cross-module database writes are forbidden; communication occurs through explicit service contracts or domain events.
4. **PostgreSQL 16**: Primary relational database for transactional integrity, policy storage, task contexts, and the immutable audit ledger.
5. **Redis 7**: High-speed cache for sliding-window trajectory state, rate limits, and policy evaluation caching.
6. **Apache Kafka**: Asynchronous event streaming platform for audit log streaming (`agentguard.audit.events`) to SIEM systems and security alerts.

---

## 3. Consequences

### Positive
- Ultra-low internal latency (in-process calls between policy, identity, and trajectory engines).
- Simplified deployment & local development via single executable JAR and `docker-compose.yml`.
- Clear package boundaries allow future extraction into microservices if scaling demands dictate.

### Negative / Trade-offs
- All domain modules share the same application deployment unit.
- Requires strict code reviews to ensure modules do not violate package isolation boundaries.
