# ADR-0005: Engineering Risk Heuristics vs. ML Model Classification Boundaries

- **Status**: Accepted
- **Date**: 2026-08-09
- **Deciders**: Lead Architect & Security Engineering Team

---

## 1. Context and Problem Statement

Security software frequently claims to use "AI risk scoring" or "Machine Learning anomaly detection". In production security platforms, conflating deterministic engineering heuristics with unvalidated ML classifier scores creates ambiguity, unexplainable decisions, and audit compliance failures.

---

## 2. Decision Outcome

We decided to explicitly separate risk evaluation into three distinct layers:

### Layer 1: Deterministic Engineering Heuristics (Current Implementation)
- **Rules**: Sequence pattern graphs (Credential Read $\rightarrow$ Exfiltration), rapid rate burst counters, parameter sensitivity checks.
- **Characteristics**: 100% deterministic, zero false positives for rule matches, fully explainable.

### Layer 2: Semantic Advisory Classifier (Current Implementation)
- **Assister**: `LlmSecurityAssister` / `MockLlmSecurityAssister` for prompt injection phrase scanning.
- **Authority**: Advisory only. Elevates risk score to trigger `REQUIRE_HUMAN_APPROVAL`, but cannot override a deterministic policy `DENY` or capability boundary.

### Layer 3: Research ML Evaluation Models (Future Extension Boundary)
- **Extension**: Offline ML classifiers (e.g. Graph Neural Networks, Transformer anomaly detectors) trained on agent execution benchmarks.
- **Boundary**: ML model scores map to advisory risk vectors in `RiskAssessment` value objects, maintaining the strict rule that ML models CAN NEVER override a policy `DENY`.

---

## 3. Consequences

### Positive
- Guarantees 100% explainability for auditors and compliance teams.
- Prevents unvalidated ML models from causing unexplainable security outages or vulnerability bypasses.
- Provides a clean research integration interface for testing experimental ML threat detectors.

### Negative / Trade-offs
- Heuristic rules require manual definition for novel attack sequence patterns.
