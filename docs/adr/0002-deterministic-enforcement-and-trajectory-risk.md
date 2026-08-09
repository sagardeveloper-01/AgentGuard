# ADR-0002: Deterministic Policy Enforcement Authority & Trajectory Risk Boundaries

- **Status**: Accepted
- **Date**: 2026-08-09
- **Deciders**: Lead Architect & Security Engineering Team

---

## 1. Context and Problem Statement

Autonomous AI agents introduce non-deterministic execution paths. Standard security evaluations often attempt to use LLMs or probabilistic ML models to decide whether an agent action is "safe".

However, relying on LLMs for final security enforcement presents severe security vulnerabilities:
1. **Prompt Injection & Jailbreaking**: Attackers can trick the LLM evaluator into approving malicious tool calls.
2. **Hallucination & Non-Determinism**: The same tool call might be approved in one run and denied in another.
3. **Unexplainable Audits**: Probabilistic security decisions cannot be deterministically proven to auditors or compliance officers.

At the same time, static rule matching alone cannot detect multi-step attack sequences where individually benign steps combine into a malicious trajectory.

---

## 2. Decision Outcome

We established a strict two-tier security authority model:

### Tier 1: Deterministic Engine (Primary Authority)
- **Dynamic Capability Scopes & ABAC/SpEL Policy Rules**: Evaluates resource parameters, action verbs, user roles, and task bounds deterministically.
- **Authority**: The Deterministic Engine has **FINAL AND UNYIELDING AUTHORITY** to issue a `DENY` or restrict capabilities. No LLM or advisory score can override a policy `DENY` or bypass parameter constraints.

### Tier 2: Stateful Trajectory & LLM Security Assister (Advisory & Risk Escalation)
- **Trajectory Graph Engine**: Tracks sliding window histories in Redis and evaluates sequence pattern graphs (e.g. `READ_CONFIG` -> `GET_KEYS` -> `OUTBOUND_HTTP`).
- **LLM Security Assister**: Scans payloads for prompt injections and natural language intent mismatch.
- **Authority**: Trajectory risk and LLM scores can **ONLY ESCALATE** risk. They can upgrade an `ALLOW` to `REQUIRE_HUMAN_APPROVAL` or `DENY`, but can **NEVER** upgrade a `DENY` or out-of-scope request to `ALLOW`.

---

## 3. Consequences

### Positive
- Prevents LLM prompt injection attacks from granting unauthorized tool execution access.
- Guarantees 100% deterministic, explainable, and audit-proven security decisions for static policies.
- Enables trajectory-aware detection of multi-step sequence attacks.

### Negative / Trade-offs
- Requires maintaining policy rule definitions and sequence pattern definitions in database storage.
- High-risk unexpected agent behaviors not explicitly covered by rules will rely on trajectory scoring or default capability limits.
