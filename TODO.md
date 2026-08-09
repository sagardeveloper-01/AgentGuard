# AgentGuard Development Roadmap & TODO Tracking

## Phase 1: Foundations & Architecture Documentation
- [x] Inspect workspace and verify environment prerequisites.
- [x] Create `ARCHITECTURE.md` detailing system topology, 14 module boundaries, and failure recovery specs.
- [x] Create `THREAT_MODEL.md` detailing 20 attack vectors, likelihood, mitigations, and residual risks.
- [x] Create `DOMAIN_MODEL.md` detailing 14 domain entities and value objects.
- [x] Create `SECURITY_MODEL.md` detailing Zero-Trust posture, dynamic capability scopes, policy precedence, and audit chaining.
- [x] Create `API_CONTRACT.md` detailing REST endpoints, JSON schemas, RFC 7807 error formats, and headers.
- [x] Maintain `TODO.md` for task tracking across all development phases.
- [x] Record Architectural Decision Records (ADRs 0001 through 0006).
- [x] Create root `pom.xml` build script configured with Java 21, Spring Boot 3.3.x, Flyway, PostgreSQL, Redis, Kafka, and Testcontainers.
- [x] Create `docker-compose.yml` local environment manifest.

---

## Phase 2: Identity, Agent Registration & Security Foundation
- [x] Implement versioned Flyway migration `V2__identity_security_schema.sql` (BCrypt password hash, ownership FK, optimistic locking `@Version`, indexes).
- [x] Implement Spring Security stateless filter chain with `BCryptPasswordEncoder`.
- [x] Implement JWT token engine (`JwtTokenProvider` & `JwtTokenValidator`) enforcing claims: `iss`, `aud`, `exp`, `sub`, `userId`, `agentId`, `role`, `principalType`.
- [x] Implement key rotation architecture (`KeyRotationServiceImpl` with `kid` headers).
- [x] Implement principal separation: `UserPrincipal` (Human User), `AgentPrincipal` (AI Agent), Service Principal.
- [x] Implement Agent Registration & Lifecycle management (`ACTIVE`, `SUSPENDED`, `REVOKED`).
- [x] Implement IDOR protection evaluator (`AgentOwnershipEvaluator`) enforcing ownership equality and privilege boundaries.
- [x] Implement MDC correlation tracking filter (`CorrelationIdFilter`).
- [x] Implement centralized RFC 7807 exception handler (`SecurityExceptionHandler`).
- [x] Log security audit events for login, failed login, agent registration, suspension, and revocation.
- [x] Write comprehensive test suite (`IdentitySecurityTest`) covering valid auth, expired tokens, bad signatures, wrong issuer/audience, suspended/revoked agents, IDOR attempts, and privilege boundaries.

---

## Phase 3: Dynamic Capability-Based Authorization
- [x] Implement Flyway migration `V3__dynamic_capabilities_schema.sql` (`capability_catalog`, `dynamic_capability_grants`).
- [x] Implement concrete capability catalog (`customer.read`, `order.cancel`, `payment.refund`, `database.export`) with sensitivity, risk category, and approval metadata.
- [x] Implement task-scoped dynamic capability grants bound to `(agentId, taskId, userId)`.
- [x] Implement parameter constraints evaluator (`ParameterConstraintEvaluator`) checking numerical ceilings (e.g. ₹5,000 > ₹1,000 limit), currencies, allowed states, and resource IDs.
- [x] Implement Deny-Overrides authorization pipeline (`AuthorizationEngineService`).
- [x] Implement `AuthorizationContext` and explainable `AuthorizationResult` DTOs.
- [x] Expose REST controllers (`CapabilityManagementController`, `AuthorizationController`).
- [x] Write extensive 14 security scenario test suite (`DynamicCapabilityAuthorizationTest`) covering valid grants, missing/expired/revoked capabilities, wrong tasks/resources, amount limit enforcement (₹5,000 blocked), explicit deny-overrides, approval thresholds, unauthorized users, cross-agent grant attempts, concurrent revocation, expired tasks, and malformed parameters.

---

## Phase 4: Secure Agent Tool Gateway & Downstream Adapters
- [x] Implement Flyway migration `V4__gateway_idempotency_schema.sql` (`gateway_idempotency_records`, `downstream_tool_registry`).
- [x] Implement server-side principal derivation security rule (ignoring client body spoofing of `agentId` or `userId`).
- [x] Implement Redis/PostgreSQL idempotency engine (`IdempotencyEngineService`) with 300-second TTL.
- [x] Implement controlled downstream tool adapters: `PaymentServiceAdapter`, `CustomerServiceAdapter`, `OrderServiceAdapter`, `EmailServiceAdapter`.
- [x] Implement `ToolAdapterRegistry` router.
- [x] Implement central `ToolGatewayService` and REST controller `ToolGatewayController` (`POST /api/v1/gateway/execute`).
- [x] Write integration test suite (`ToolGatewayIntegrationTest`) verifying gateway proxy execution, idempotency replay protection, ungranted tool block, and error handling.

---

## Phase 5: Explainable Runtime Risk Engine
- [x] Implement Flyway migration `V5__risk_engine_schema.sql` (`risk_assessment_records`).
- [x] Implement centralized risk engine configuration (`RiskEngineConfig`) binding weights and heuristic thresholds.
- [x] Implement 10 transparent deterministic risk signal evaluators (`SENSITIVE_CAPABILITY`, `SENSITIVE_RESOURCE`, `HIGH_TRANSACTION_VALUE`, `TASK_CAPABILITY_MISMATCH`, `REPEATED_DENIED_ACTIONS`, `UNUSUAL_ACTION_FREQUENCY`, `PRIVILEGE_ESCALATION_ATTEMPT`, `ABNORMAL_RESOURCE_ACCESS`, `SUSPICIOUS_PARAMETER_CHANGE`, `DANGEROUS_CAPABILITY_COMBINATION`).
- [x] Implement core `ExplainableRiskEngine` normalizing risk scores [0.00-1.00] and mapping to decision levels (`LOW`, `MEDIUM`, `HIGH`, `CRITICAL`).
- [x] Implement Micrometer Prometheus metrics (`risk_assessments_total`, `high_risk_actions_total`, `critical_actions_blocked_total`, `approval_required_total`).
- [x] Integrate `ExplainableRiskEngine` into `AuthorizationEngineService`.
- [x] Expose REST controller `RiskEngineController` (`POST /api/v1/risk/evaluate`).
- [x] Write test suite (`ExplainableRiskEngineTest`) verifying all 10 signals, compounding scores, boundary values, deterministic reproducibility, and Prometheus metrics.

---

## Phase 6: Trajectory-Aware Behavior Analysis
- [x] Implement Flyway migration `V6__trajectory_engine_schema.sql` (`trajectory_events`, `trajectory_pattern_detections`).
- [x] Implement 7 configurable trajectory pattern detectors (`PatternA_AccountTakeover`, `PatternB_DataExfiltration`, `PatternC_BruteForceEscalation`, `PatternD_SelfRefundTampering`, `PatternE_BulkHarvestExfiltration`, `PatternF_BurstLoopMisuse`, `PatternG_CapabilityEscalation`).
- [x] Implement `TrajectoryEngineService` handling sequence sorting, deduplication (`eventId`), and cumulative risk scoring ($R_{traj}$).
- [x] Implement Experimental Framework Mode Switcher (`ExperimentalWorkloadEvaluator`) enabling workload replay across `STATIC_RBAC`, `DYNAMIC_CAPABILITY`, and `DYNAMIC_TRAJECTORY_AWARE` modes.
- [x] Expose REST controller `TrajectoryController` (`GET /api/v1/trajectory/{taskId}`).
- [x] Update `THREAT_MODEL.md` with trajectory sequence threat vectors (T-21 through T-27).
- [x] Write integration test suite (`TrajectoryEngineIntegrationTest`) verifying all 7 pattern detectors, event deduplication, out-of-order sequence sorting, and experimental mode switcher evaluation.

---

## Phase 7: Human-in-the-Loop Security Approval
- [x] Implement Flyway migration `V7__hitl_approval_schema.sql` (`approval_requests`, `approval_policies`).
- [x] Implement 10 mandatory security rules: Self-Approval Prohibition, Role Privilege Boundaries, Exact Parameter Hash Binding, Parameter Tampering Invalidation, 15-min TTL Expiration, Cryptographic Single-Use Tokens, Rejection Permanence, Expired Invalidation, Idempotent Callbacks, JPA `@Version` Optimistic Locking.
- [x] Implement `ApprovalWorkflowService`.
- [x] Expose REST controller `ApprovalController` (`POST /api/v1/approval/request`, `GET /api/v1/approval/{requestId}`, `POST /api/v1/approval/{requestId}/approve`, `POST /api/v1/approval/{requestId}/reject`, `POST /api/v1/approval/callback`).
- [x] Write security and concurrency test suite (`HitlApprovalWorkflowTest`) covering single-use tokens, parameter tampering detection, self-approval prohibition, replay protection, rejection permanence, and optimistic locking concurrency control.

---

## Phase 8: Controlled AI Integration
- [x] Implement provider abstraction (`LlmProviderAdapter`, `MockLlmProviderAdapter`).
- [x] Implement `SensitiveDataRedactor` scrubbing bearer tokens, API keys, passwords, credit card numbers, emails, and SSNs.
- [x] Implement 5 AI assistance functions: Task Intent Extraction, Capability Recommendation (Advisory), Human-Readable Risk Explanation, Security Incident Summarization, and Prompt Injection Scanner.
- [x] Implement deterministic fail-safe fallback posture (`DETERMINISTIC_FALLBACK`) ensuring LLM provider outages NEVER disable authorization.
- [x] Register Micrometer Prometheus metrics (`agentguard.ai.requests.total`, `agentguard.ai.failures.total`, `agentguard.ai.latency.seconds`).
- [x] Expose REST controller `AiSecurityController` (`/api/v1/ai/**`).
- [x] Write safety and integration test suite (`ControlledAiIntegrationTest`) verifying sensitive data redaction, hallucinated capability filtering, provider outage fail-safe, prompt injection assistance, and observability metrics.

---

## Phase 9: Security Attack Simulator & Experiment Dataset
- [x] Implement 14 security attack scenarios and benign workloads (`ScenarioRegistry`).
- [x] Implement `SecurityAttackSimulatorService` replaying workloads across `STATIC_RBAC`, `DYNAMIC_CAPABILITY`, and `DYNAMIC_TRAJECTORY_AWARE` modes.
- [x] Implement machine-readable dataset exporter (`ExperimentDatasetExporter`) in JSON and CSV formats.
- [x] Expose REST controller `ExperimentController` (`/api/v1/experiment/**`).
- [x] Update `SECURITY.md`, `API_CONTRACT.md`, and `ARCHITECTURE.md`.
- [x] Write empirical evaluation test suite (`SecurityAttackSimulatorTest`) verifying attack scenario prevention rates, benign workload completion, and machine-readable JSON/CSV dataset exports.

---

## Phase 10: Experimental Evaluation Framework
- [x] Implement 4 comparative system baselines (`NO_GOVERNANCE`, `STATIC_RBAC`, `DYNAMIC_CAPABILITY`, `DYNAMIC_TRAJECTORY_AWARE`).
- [x] Implement statistical metric aggregator (`ExperimentRunnerService`) computing Security, Utility, Performance (P50/P95/P99 latencies), and Reliability metrics over $N$ repetitions.
- [x] Implement sample size validity checker flagging $N < 5$ runs.
- [x] Implement research paper publication table generator (`ResearchPaperReportGenerator`) formatting Markdown and LaTeX tables.
- [x] Expose REST controller `EvaluationFrameworkController` (`/api/v1/evaluation/**`).
- [x] Write formal experimental test suite (`ExperimentalEvaluationFrameworkTest`) verifying baseline comparative runs, research hypothesis validation, sample size warnings, and paper table formatting.

---

## Phase 11: Observability and Operations
- [x] Implement 12 Prometheus metric counters and timers (`AgentGuardMetrics`).
- [x] Implement 8 Grafana dashboard definitions (`dashboards/1_agent_security_overview.json` through `8_ai_provider_health.json`).
- [x] Implement Spring Actuator Health Indicator (`AgentGuardHealthIndicator`) monitoring PostgreSQL, Redis, Kafka, LLM provider, and Downstream tools.
- [x] Implement fail-safe dependency outage degradation posture (PostgreSQL fail-closed, Redis in-memory fallback, Kafka local ledger queue fallback, LLM deterministic policy fallback).
- [x] Expose REST controller `ObservabilityController` (`/api/v1/observability/**`).
- [x] Write operational test suite (`ObservabilityAndOperationsTest`) verifying Prometheus metrics, Spring Actuator health indicators, and fail-safe dependency outage policies.

---

## Phase 12: Security Operations Dashboard
- [x] Implement single-page web application (SPA) under `src/main/resources/static/` (`index.html`, `css/app.css`, `js/api.js`, `js/app.js`).
- [x] Implement 12 connected main screens (Overview, Agents, Agent Profile, Active Tasks, Decisions Stream, Risk Incidents, Trajectory Viewer, Approval Queue, Policies, Capabilities, Audit Ledger, Empirical Research Dashboard).
- [x] Implement authenticated REST API integration (`Authorization: Bearer <jwt>`).

---

## Phase 13: Adversarial Testing and Hardening
- [x] Analyze and test 25+ attack vectors (auth bypass, IDOR, token reuse, capability tampering, single-use approval replay, parameter tampering, prompt injection, LLM hallucination).
- [x] Conduct static code review for SQL injection, Command injection, SSRF, Path traversal, Sensitive logging, Secret leakage, Insecure defaults, and Broken Access Control.
- [x] Write comprehensive adversarial test suite (`AdversarialTestingSuiteTest.java`) with 10 attack scenario tests.
- [x] Create formal audit report [`SECURITY_TEST_REPORT.md`](file:///C:/Users/ganth/.gemini/antigravity-ide/brain/8845cfce-1fd8-4a72-84a0-28bc28523f0b/SECURITY_TEST_REPORT.md) detailing findings SEC-01 through SEC-10, root causes, hardening fixes, and regression test cases.
- [x] Execute `mvn test` verifying **96/96 unit and integration security scenario tests pass cleanly**.
