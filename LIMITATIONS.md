# AgentGuard Engineering Limitations & System Scope

This document provides an honest assessment of AgentGuard's technical limitations, operational trade-offs, system boundaries, assumptions, and areas identified for future research.

---

## 1. Explicit System Boundaries & Scope

AgentGuard is designed specifically as a **runtime policy enforcement and authorization gateway** for autonomous AI agent tool executions. 

- **In-Scope**: Authenticating agents, managing task-scoped capabilities, proxying downstream tool calls, evaluating transparent risk rules, tracking multi-step action trajectories, and managing HITL approval queues.
- **Out-of-Scope**: Fine-tuning LLM model weights, controlling internal transformer activations, protecting client browser devices from malware, or managing external cloud infrastructure security.

---

## 2. Technical Limitations & Trade-Offs

### A. Heuristic Prompt Injection Detection
Prompt injection scanning (`PromptScanResult`, `SensitiveDataRedactor`) uses regex patterns and structural classification. **AgentGuard does NOT claim to prevent 100% of all unknown adversarial prompt injections.** Novel or obfuscated natural language attacks may evade prompt scanning. AgentGuard mitigates this by relying on **deterministic runtime policy enforcement** rather than prompt filters alone.

### B. Distributed Trajectory State Synchronization
Tracking task-scoped action sequences across multiple instances of AgentGuard requires centralized state synchronization via Redis or database locks. Under extreme throughput (>10,000 requests/sec), sequence ordering checks introduce latency overhead (up to ~6.5ms P95 latency).

### C. LLM Provider Non-Determinism
External LLM provider endpoints (e.g. OpenAI, Anthropic, Ollama) exhibit non-deterministic response latency and variance. AgentGuard addresses this by decoupling security decisions from LLM output—falling back to deterministic enforcement (`DETERMINISTIC_FALLBACK`) whenever provider timeouts or outages occur.

---

## 3. Core Assumptions

1. **Authenticated Upstream Identity**: Upstream API callers or agent runners authenticate using valid JWT credentials issued by trusted Identity Providers (IdP).
2. **Secured Storage Backend**: PostgreSQL database instances and Redis instances hosting idempotency records are deployed within isolated network subnets.
3. **Controlled Tool Gateway Proxy**: Downstream tools and microservices execute tool requests *only* through the AgentGuard Gateway proxy.

---

## 4. Future Research & Roadmap

- **Distributed Graph Trajectory Analysis**: Transitioning sequence evaluation to graph-based pattern matching for complex multi-agent collaborative workflows.
- **Zero-Knowledge Audit Receipts**: Implementing cryptographic zk-SNARK receipts for privacy-preserving audit verification across multi-tenant enterprise boundaries.
