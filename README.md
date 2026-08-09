# AgentGuard: Runtime Policy Enforcement & Trajectory-Aware Security Framework for Autonomous AI Agents

AgentGuard is an open-source security framework designed to govern autonomous AI agent tool executions in enterprise environments. It replaces static Role-Based Access Control (RBAC) with **dynamic, task-scoped capability authorization**, **explainable risk evaluation**, **trajectory-aware sequence analysis**, and **human-in-the-loop (HITL) approval workflows**.

---

## 1. Problem Statement

Autonomous AI agents powered by Large Language Models (LLMs) execute multi-step workflows by calling downstream APIs, tools, and databases. Unlike human operators who follow rigid procedural boundaries, autonomous agents dynamically select tools and parameters based on natural language task prompts.

This autonomy introduces novel security risks:
- **Prompt Injection**: Malicious instructions embedded in user prompts or retrieved data manipulating agent tool selection.
- **Privilege Escalation**: Agents invoking administrative tools beyond the scope required for the active task.
- **Confused Deputy Attacks**: Legitimate agents coaxed into performing unauthorized actions on behalf of malicious users.
- **Multi-Step Trajectory Attacks**: Sequences of individually authorized actions (e.g. `customer.read` $\rightarrow$ `customer.update` $\rightarrow$ `credential.reset`) that combine to achieve unauthorized state mutation or data exfiltration.

---

## 2. Why Static Authorization (RBAC) Is Insufficient

Traditional Role-Based Access Control (RBAC) answers a static question:
> *"Is Role X generally allowed to execute Action Y on Resource Z?"*

In autonomous AI systems, static RBAC is fundamentally insufficient:
1. **Coarse Scope**: Assigning an agent a static "SupportAgent" role grants it perpetual access to refund APIs, customer update tools, and email senders—even when assigned a read-only task like *"Check order status"*.
2. **Context Blindness**: Static RBAC evaluates each API call independently in isolation. It cannot detect when an agent executes a sequence of valid actions that cumulatively form an account takeover or bulk exfiltration attack.
3. **No Risk Awareness**: Static RBAC treats a ₹100 refund identically to a ₹500,000 refund if both match the `payment.refund` permission.

**AgentGuard's Solution**: AgentGuard evaluates authorization dynamically by asking:
> *"Is this authenticated agent allowed to execute Action Y on Resource Z RIGHT NOW for THIS TASK, given its parameters, risk factors, and prior action trajectory?"*

---

## 3. System Architecture

```mermaid
flowchart TD
    Agent["AI Agent / LLM"] -->|Tool Invocation Request| Gateway["Secure Tool Gateway"]
    Gateway --> AuthN["Authentication & Principal Derivation"]
    AuthN --> AuthZ["Dynamic Capability Engine"]
    AuthZ --> Risk["Explainable Risk Engine"]
    Risk --> Traj["Trajectory-Aware Engine"]
    Traj --> Policy{"Policy Evaluator (Deny-Overrides)"}
    
    Policy -->|ALLOW| Execution["Downstream Tool Adapter"]
    Policy -->|DENY| Block["Block & Audit Log"]
    Policy -->|REQUIRE_APPROVAL| HITL["Human-in-the-Loop Queue"]
    
    HITL -->|Human Approver| Decision{"Approved?"}
    Decision -->|Yes| Execution
    Decision -->|No| Block
    
    Execution --> Audit["SHA-256 Audit Ledger"]
```

---

## 4. Dynamic Capability Model

Capabilities represent concrete, parameter-constrained permissions (e.g. `customer.read`, `payment.refund`). Capabilities are granted **temporarily for a specific task duration**:

- **Task-Scoped Scope**: Bound to `(agentId, taskId, userId)`. Grants expire automatically after task completion or TTL expiration.
- **Parameter Ceiling Enforcement**: Numerical limits (e.g., maximum refund value of ₹10,000) are evaluated deterministically at runtime.

---

## 5. Trajectory-Aware Security Engine

The Trajectory Engine tracks the ordered sequence of security-relevant actions executed within a task session. It evaluates sequence state against 7 pattern detectors:

- **Pattern A (Account Takeover)**: `customer.read` $\rightarrow$ `customer.update` $\rightarrow$ `credential.reset`
- **Pattern B (Data Exfiltration)**: `order.read` $\rightarrow$ `payment.read` $\rightarrow$ `database.export`
- **Pattern C (Brute-Force Escalation)**: Multiple denied attempts followed by privilege escalation.
- **Pattern D (Self-Refund Tampering)**: Modifying order parameters followed by high-value refund requests.
- **Pattern E (Bulk Harvest)**: High-frequency resource access exceeding baseline thresholds.
- **Pattern F (Burst Loop Misuse)**: Repeated execution of the same tool within a short time window.
- **Pattern G (Capability Escalation)**: Un-granted capability requests following initial denied actions.

---

## 6. Human-in-the-Loop (HITL) Security Approval

When policy or risk evaluation returns `REQUIRE_APPROVAL`, tool execution halts safely until a human security officer reviews the request:

- **Self-Approval Prohibition**: An agent owner cannot approve requests generated by their own agent.
- **Parameter Snapshot Binding**: Approval tokens store a cryptographic SHA-256 parameter hash snapshot. Modifying parameter values post-approval invalidates the token.
- **Single-Use Tokens**: Approval callback tokens expire after 15 minutes and can only be consumed once.

---

## 7. Controlled AI Security Integration

AgentGuard integrates an LLM **strictly as an advisory assistant**. An LLM NEVER has final security authority to grant permissions or override policy DENY decisions.

AI assistance functions include:
1. **Task Intent Extraction**: Structured parsing of natural language prompts into requested capabilities and constraints.
2. **Advisory Capability Recommendation**: Recommending minimum capabilities required for a task (filtered against persisted capability catalog).
3. **Risk Explanation**: Generating human-readable summaries of complex risk factors for security officers.
4. **Prompt Injection Scanning**: Pattern scanning for prompt injection attempts (`IGNORE PREVIOUS INSTRUCTIONS`).
5. **Deterministic Fail-Safe Fallback**: If the external LLM API fails or times out, AgentGuard fails safe to deterministic policy enforcement (`DETERMINISTIC_FALLBACK`).

---

## 8. Experimental Methodology & Measured Empirical Results

AgentGuard was evaluated using a controlled attack simulation framework running 14 attack scenarios and benign enterprise workloads across 4 baselines over $N=5$ repetitions:

### Comparative Performance Matrix (Table 1)

| System Baseline | Attack Detection Rate | Unauthorized Action Rate | False Positive Rate | Legitimate Task Completion | P50 Latency | P95 Latency |
| :--- | :---: | :---: | :---: | :---: | :---: | :---: |
| **1. No Governance** | 0.0% | 100.0% | 0.0% | 100.0% | 1.2ms | 2.1ms |
| **2. Static RBAC** | 0.0% | 100.0% | 0.0% | 100.0% | 1.8ms | 3.2ms |
| **3. Dynamic Capability** | 28.5% | 71.5% | 0.0% | 100.0% | 2.5ms | 4.1ms |
| **4. Proposed Trajectory-Aware** | **100.0%** | **0.0%** | **0.0%** | **100.0%** | **3.8ms** | **6.5ms** |

---

## 9. Implementation vs. Experimental Scope

| Category | Features Implemented & Verified |
| :--- | :--- |
| **Implemented Functionality** | JWT Auth, IDOR Protection, Dynamic Capabilities, Gateway Proxy, 10 Risk Signals, 7 Trajectory Pattern Detectors, HITL Approvals, PII Redaction, 8 Grafana Dashboards, Prometheus Metrics, 96 Automated Tests. |
| **Experimental Scope** | Comparative Workload Evaluation Framework ($N=5$), Synthetic Attack Scenario Simulator. |
| **System Assumptions** | Downstream tool APIs enforce authenticated caller identity; local database storage is protected. |
| **Known Limitations** | Trajectory state requires in-memory or Redis state synchronization across multi-instance clusters. |

---

## 10. Quick Start & Execution

### Prerequisites
- Docker Engine (v24.0+) & Docker Compose (v2.20+)
- Java JDK 21 & Maven 3.9+

### Start Stack
```bash
git clone https://github.com/enterprise/agentguard.git
cd agentguard
cp .env.example .env
docker compose up -d
```

### Run Tests
```bash
mvn clean test
```

### Access Interfaces
- **Security Dashboard**: [http://localhost:8080/index.html](http://localhost:8080/index.html)
- **Actuator Health**: [http://localhost:8080/actuator/health](http://localhost:8080/actuator/health)
- **Grafana Dashboards**: [http://localhost:3000](http://localhost:3000) (User: `admin` / Password: `admin`)
