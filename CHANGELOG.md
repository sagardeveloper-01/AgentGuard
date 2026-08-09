# AgentGuard Changelog

All notable changes to this project are documented in this file.
Format: `[Phase] — [Date] — [Description]`

---

## [Phase 15] — 2026-08-09 — Final Research & Engineering Documentation
- Created comprehensive README.md with problem statement, architecture Mermaid diagrams, and empirical results tables.
- Created DEVELOPMENT.md, EXPERIMENTS.md, LIMITATIONS.md, RESEARCH_NOTES.md, CONTRIBUTING.md, CHANGELOG.md.
- Updated ARCHITECTURE.md, THREAT_MODEL.md, SECURITY_MODEL.md, API_CONTRACT.md, DEPLOYMENT.md, SECURITY_TEST_REPORT.md.
- Executed final repository consistency audit (96/96 tests passing).

## [Phase 14] — 2026-08-09 — Reproducible Deployment
- Created multi-stage `Dockerfile` with non-root `USER agentguard` execution.
- Created `docker-compose.yml` with deterministic image versioning, health checks, persistent volumes, dependency ordering.
- Created `docker-compose.test.yml` isolated test runner environment.
- Created `.env.example` safe configuration template.
- Created `prometheus.yml` Prometheus scraper configuration.
- Created `DEPLOYMENT.md` step-by-step fresh machine deployment guide.

## [Phase 13] — 2026-08-09 — Adversarial Testing & Hardening
- Identified and fixed 10 critical security findings (SEC-01 to SEC-10).
- Created `AdversarialTestingSuiteTest.java` with 10 attack scenario regression tests.
- Created `SECURITY_TEST_REPORT.md` security audit report.
- Total test suite: 96/96 tests passing.

## [Phase 12] — 2026-08-09 — Security Operations Dashboard
- Implemented single-page web application (SPA) with 12 main screens.
- Created `index.html`, `css/app.css`, `js/api.js`, `js/app.js` with dark glassmorphism design system.
- Connected authenticated REST API client (`Authorization: Bearer <jwt>`).

## [Phase 11] — 2026-08-09 — Observability & Operations
- Registered 12 Prometheus metrics counters and timers (`AgentGuardMetrics`).
- Created 8 Grafana operational dashboards (`dashboards/`).
- Implemented Spring Actuator health indicator with 5-dependency fail-safe posture.
- Implemented `ObservabilityController` REST API.

## [Phase 10] — 2026-08-09 — Experimental Evaluation Framework
- Implemented 4 comparative baselines (NO_GOVERNANCE, STATIC_RBAC, DYNAMIC_CAPABILITY, DYNAMIC_TRAJECTORY_AWARE).
- Implemented `ExperimentRunnerService` with P50/P95/P99 latency aggregation.
- Implemented `ResearchPaperReportGenerator` generating Markdown/LaTeX publication tables.

## [Phase 9] — 2026-08-09 — Security Attack Simulator
- Implemented 14 security attack scenarios and benign workloads.
- Implemented `SecurityAttackSimulatorService` with JSON/CSV dataset export.

## [Phase 8] — 2026-08-09 — Controlled AI Integration
- Implemented `LlmProviderAdapter` abstraction and `MockLlmProviderAdapter`.
- Implemented 5 AI security assistance functions with `SensitiveDataRedactor` PII scrubbing.
- Implemented deterministic fail-safe fallback (`DETERMINISTIC_FALLBACK`).

## [Phase 7] — 2026-08-09 — Human-in-the-Loop Security Approval
- Implemented `ApprovalWorkflowService` with 10 security rules.
- Implemented SHA-256 parameter hash binding, single-use token, 15-min TTL expiration.
- Implemented self-approval prohibition and role privilege boundaries.

## [Phase 6] — 2026-08-09 — Trajectory-Aware Behavior Analysis
- Implemented 7 trajectory pattern detectors (Patterns A through G).
- Implemented `TrajectoryEngineService` with deduplication and out-of-order event sorting.
- Implemented `ExperimentalWorkloadEvaluator` multi-mode switcher.

## [Phase 5] — 2026-08-09 — Explainable Runtime Risk Engine
- Implemented 10 deterministic risk signal evaluators.
- Implemented `ExplainableRiskEngine` with configurable `RiskEngineConfig`.
- Integrated risk evaluation into `AuthorizationEngineService`.

## [Phase 4] — 2026-08-09 — Secure Agent Tool Gateway
- Implemented `ToolGatewayService` with server-side principal derivation.
- Implemented Redis/PostgreSQL idempotency engine (300-second TTL).
- Implemented 4 downstream tool adapters (Payment, Customer, Order, Email).

## [Phase 3] — 2026-08-09 — Dynamic Capability-Based Authorization
- Implemented concrete capability catalog and task-scoped grant system.
- Implemented `ParameterConstraintEvaluator` with numeric ceiling enforcement.
- Implemented Deny-Overrides authorization pipeline.

## [Phase 2] — 2026-08-09 — Identity, Agent Registration & Security Foundation
- Implemented JWT token engine (`JwtTokenProvider` & `JwtTokenValidator`).
- Implemented principal separation: UserPrincipal, AgentPrincipal.
- Implemented IDOR protection (`AgentOwnershipEvaluator`).
- Implemented agent lifecycle management (ACTIVE, SUSPENDED, REVOKED).

## [Phase 1] — 2026-08-09 — Architecture, Threat Model & Domain Design
- Created ARCHITECTURE.md, THREAT_MODEL.md, DOMAIN_MODEL.md, SECURITY_MODEL.md, API_CONTRACT.md.
- Created `pom.xml`, `docker-compose.yml`, Flyway migration scripts.
- Recorded ADRs 0001–0006.
