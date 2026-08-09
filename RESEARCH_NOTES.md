# AgentGuard Research Notes & Theoretical Foundation

This document outlines the theoretical security model, mathematical definitions, sequence taxonomy, and academic context underpinning AgentGuard's trajectory-aware dynamic authorization architecture.

---

## 1. Theoretical Background

Autonomous AI agents introduce non-deterministic execution paths into software systems. Traditional authorization frameworks (RBAC, ABAC) rely on stateless evaluation models:

$$\text{Decision} = f(\text{Principal}, \text{Resource}, \text{Action}, \text{Environment})$$

In autonomous systems, stateless evaluation fails because safety depends on **past action history within an active session trajectory**:

$$\text{Decision}_t = f(\text{Principal}, \text{Resource}, \text{Action}, \text{Task}, \text{Parameters}, \mathcal{T}_{<t})$$

where $\mathcal{T}_{<t} = (e_1, e_2, \dots, e_{t-1})$ represents the ordered sequence of prior security events recorded during task execution.

---

## 2. Sequence-Based Attack Taxonomy

AgentGuard classifies multi-step sequence attacks into 7 distinct categories:

1. **Privilege Escalation Chains**: Progressing from low-sensitivity read operations to high-sensitivity administrative mutations within a single task session.
2. **Data Exfiltration Pipelines**: Interleaving data retrieval across multiple restricted resources followed by bulk export tools.
3. **Brute-Force Probing**: Repeatedly invoking denied capabilities with varied parameters to probe policy boundaries.
4. **Parameter Tampering Cascades**: Modifying parameter fields (e.g. shipping address, price discount) prior to initiating financial transactions.
5. **Resource Harvesting Loops**: Executing high-frequency read loops to harvest customer records before session revocation.
6. **Burst Loop Misuse**: Triggering rapid tool execution loops intended to cause Denial of Service (DoS) on downstream tool APIs.
7. **Capability Escalation**: Requesting un-granted capabilities immediately after receiving an initial authorization denial.

---

## 3. Mathematical Risk Formulation

The total risk score $R_{total}(e_t)$ for an incoming execution request $e_t$ is computed deterministically as:

$$R_{total}(e_t) = \min\left(1.0, \sum_{i=1}^{K} w_i \cdot S_i(e_t) + R_{traj}(\mathcal{T}_{<t})\right)$$

where:
- $S_i(e_t) \in [0, 1]$ represents the $i$-th deterministic risk signal (e.g., transaction value, capability mismatch).
- $w_i \in [0, 1]$ represents the configured signal weight.
- $R_{traj}(\mathcal{T}_{<t})$ represents the cumulative trajectory pattern score evaluated over prior events.
