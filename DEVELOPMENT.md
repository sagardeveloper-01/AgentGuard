# AgentGuard Developer Guide

This guide details environment setup, project structure, build procedures, database schema migration guidelines, and testing practices for developers contributing to AgentGuard.

---

## 1. Prerequisites & Environment Setup

### Required Software
- **Java JDK 21**: OpenJDK 21 or Eclipse Temurin JDK 21.
- **Apache Maven**: Version 3.9.0 or higher.
- **Docker & Docker Compose**: Docker Engine 24.0+ for running local dependencies (PostgreSQL, Redis, Kafka).

---

## 2. Project Build & Compilation Commands

### Compile Project
```bash
mvn clean compile
```

### Execute Unit & Integration Test Suite
```bash
mvn test
```

### Run Application Locally
Start local infrastructure services first:
```bash
docker compose up -d postgres redis kafka
```
Run Spring Boot application:
```bash
mvn spring-boot:run
```

---

## 3. Database Migrations (Flyway)

AgentGuard uses **Flyway** for version-controlled database migrations. SQL migration scripts reside under:
`src/main/resources/db/migration/`

- `V1__init_schema.sql`: Initial core tables.
- `V2__identity_security_schema.sql`: Identity, users, agents, passwords, and security roles.
- `V3__dynamic_capabilities_schema.sql`: Capability catalog and dynamic task grants.
- `V4__gateway_idempotency_schema.sql`: Gateway proxy idempotency records.
- `V5__risk_engine_schema.sql`: Risk assessment records.
- `V6__trajectory_engine_schema.sql`: Trajectory events and pattern detections.
- `V7__hitl_approval_schema.sql`: HITL approval requests and policies.

To run migrations manually via Maven:
```bash
mvn flyway:migrate
```

---

## 4. Code Structure & Package Organization

```
src/main/java/com/agentguard/
├── ai/              # Provider abstraction, prompt scanning, sensitive data redactor
├── approval/        # HITL workflow service, policies, token validation
├── audit/           # Cryptographic SHA-256 block-linked audit ledger
├── authorization/   # Dynamic capability engine, parameter constraints, authorization pipeline
├── capabilities/    # Concrete capability catalog and dynamic grant repositories
├── enforcement/     # Runtime enforcement engine and experimental workload evaluator
├── evaluation/      # Baseline runner service, metric aggregator, research report generator
├── experiment/      # Attack simulator engine, 14 scenario registries, dataset exporters
├── health/          # Custom Spring Actuator health indicator
├── identity/        # Agent registration, user identity, lifecycle management
├── observability/   # Prometheus metrics registry and Grafana controllers
├── policy/          # Policy evaluator and capability scope services
├── risk/            # Explainable deterministic risk engine and 10 signal evaluators
├── security/        # Spring Security filter chain, JWT provider, IDOR evaluator
├── toolgateway/     # Central gateway proxy, idempotency engine, downstream adapters
└── trajectory/      # Trajectory engine service and 7 pattern detectors
```

---

## 5. Testing Practices

All new features or security bug fixes must include unit or integration test coverage. Tests use JUnit 5, Mockito, and Spring Boot Test:

- **Naming Convention**: `*Test.java` for unit tests, `*IntegrationTest.java` for integration tests.
- **Assertion Standards**: Use standard JUnit 5 assertions (`assertEquals`, `assertTrue`, `assertThrows`).
