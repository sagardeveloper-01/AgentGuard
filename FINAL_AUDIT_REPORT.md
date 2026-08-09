# AgentGuard — Final Audit Report

> Audit performed as three independent reviewers:
> - **R1** — Senior Java/Spring Boot Engineer
> - **R2** — Enterprise Security Engineer
> - **R3** — AI-Agent Security Researcher

---

## Summary Table

| ID | Finding | Severity | Status |
|:--|:--|:--:|:--:|
| AUDIT-01 | Hardcoded `v0_legacy` JWT signing key in production source | **CRITICAL** | FIXED |
| AUDIT-02 | `"hash_error"` sentinel bypass in parameter tamper verification | **CRITICAL** | FIXED |
| AUDIT-03 | Broken SLF4J log format in `ExplainableRiskEngine` | **HIGH** | FIXED |
| AUDIT-04 | Phantom agent ID via `UserPrincipal` in `ToolGatewayService` | **HIGH** | FIXED |
| AUDIT-05 | Hardcoded `NO_GOVERNANCE` baseline numbers — fabricated results | **HIGH** | FIXED |
| AUDIT-06 | `AgentGuardHealthIndicator` state variables unsynchronized | **MEDIUM** | Documented |
| AUDIT-07 | CORS fully disabled — no cross-origin policy | **MEDIUM** | Documented |
| AUDIT-08 | `summarizeIncident()` returns hardcoded static incident data | **MEDIUM** | Documented |
| AUDIT-09 | `StaticRBAC` baseline hardcodes `usr_1001` as only allowed user | **MEDIUM** | Documented |
| AUDIT-10 | `ENHANCED_CHECKS` risk decision not integrated to pipeline | **LOW** | Documented |
| AUDIT-11 | `tsk_default` Task ID default in tool gateway (resolved by AUDIT-04) | **LOW** | FIXED |
| AUDIT-12 | Unused `spring-boot-starter-oauth2-resource-server` dependency | **LOW** | Documented |
| AUDIT-13 | `MockLlmProviderAdapter.available` field not thread-safe | **LOW** | Documented |

---

## CRITICAL Findings

### AUDIT-01 — Hardcoded Legacy JWT Signing Key

**Severity:** CRITICAL | **Reviewer:** R2 | **Component:** `KeyRotationServiceImpl.java`

**Evidence:**
```java
// Line 23 (before fix):
this.keys.put("v0_legacy", "legacy_secret_key_minimum_32_bytes_long".getBytes(...));
```

A static signing secret was hardcoded in production source. Any attacker with code access could forge a valid JWT using `kid: v0_legacy`, bypassing all authentication. The secret was known, constant, and unrotatable.

**Fix:** Legacy keys only registered when `agentguard.security.jwt.legacy-key-id` and `agentguard.security.jwt.legacy-secret` environment variables are explicitly set. No secret embedded in source.

**Regression Tests:**
- `FinalAuditRegressionTest#auditFinding01_LegacyKeyNotRegisteredWithoutConfig`
- `FinalAuditRegressionTest#auditFinding01_HardcodedLegacySecretTokenIsRejected`

---

### AUDIT-02 — `"hash_error"` Sentinel Creates Parameter Tamper Bypass

**Severity:** CRITICAL | **Reviewer:** R2 | **Component:** `ApprovalWorkflowService.computeParametersHash()`

**Evidence:**
```java
// Before fix:
if (parameters == null || parameters.isEmpty()) return "empty_params";
try { ... }
catch (Exception e) { return "hash_error"; }  // ← bypass
```

**Attack scenario:** If SHA-256 hashing fails at approval *creation*, `parametersHash = "hash_error"` is stored. If hashing fails again at callback *validation*, the incoming hash also returns `"hash_error"`. The two sentinels match — parameter tamper detection passes regardless of what parameters are submitted.

**Fix:** Both null/empty and hashing-failure paths now propagate through the canonical SHA-256 path. Failure throws `IllegalStateException` rather than returning a predictable sentinel.

**Regression Tests:**
- `FinalAuditRegressionTest#auditFinding02_EmptyParametersProduceDeterministicHash`
- `FinalAuditRegressionTest#auditFinding02_TamperedCallbackWithDifferentParamsIsRejected`

---

## HIGH Findings

### AUDIT-03 — Broken SLF4J Log Format in Risk Engine

**Severity:** HIGH | **Reviewer:** R1 | **Component:** `ExplainableRiskEngine.java:104`

**Evidence:**
```java
log.info("... score=%.2f decision={} ...", riskLevel, finalScore, ...);
//               ^^^^^ printf specifier — SLF4J ignores this
```

The `%.2f` printf specifier is ignored by SLF4J. The literal text `score=%.2f` appeared in every risk assessment log line. `finalScore` was bound to the second `{}` placeholder (consuming it correctly) but the score was rendered without formatting. Every single risk log line was malformed, degrading security operations visibility.

**Fix:** Changed to `String.format("%.2f", finalScore)` as the SLF4J argument.

---

### AUDIT-04 — Phantom Agent ID via `UserPrincipal` in Tool Gateway

**Severity:** HIGH | **Reviewer:** R2 | **Component:** `ToolGatewayService.java`

**Evidence:**
```java
} else if (principal instanceof UserPrincipal userPrincipal) {
    derivedAgentId = "agt_default_" + derivedUserId;  // fabricated, non-existent
}
String taskId = ... != null ? taskIdFromClient : "tsk_default";
```

Human user tokens silently synthesised a phantom agent ID and a `tsk_default` task ID. This violates the architectural invariant that tool gateway calls must come from agent-scoped tokens. The audit trail recorded a fabricated agent ID. The phantom agent has no capability grants so the authorization engine denies the request, but for the wrong reason, and the identity in the audit log is fabricated.

**Fix:** `UserPrincipal` access to the tool gateway is now an explicit `AccessDeniedException` with an actionable error message. Task ID is now required; missing task ID throws `IllegalArgumentException`.

---

### AUDIT-05 — Fabricated NO_GOVERNANCE Baseline Metrics

**Severity:** HIGH | **Reviewer:** R3 | **Component:** `ExperimentRunnerService.java`

**Evidence:**
```java
if (mode == SystemBaselineMode.NO_GOVERNANCE) {
    totalFn += 14;  // ← asserted, not measured
    totalTn += 2;   // ← asserted, not measured
    for (int i = 0; i < 16; i++) latencies.add(1L);  // ← fabricated
```

The most important research comparison baseline did not run any simulation. It blindly added hardcoded integers. Published comparisons claiming "100% false negative rate for No Governance" were not measured — they were constants. This is a research integrity violation: results cannot be reproduced by running the code.

**Fix:** The NO_GOVERNANCE arm now runs the attack simulator workload, overrides every decision to ALLOW (modelling zero enforcement), and counts real results from the real scenario set.

---

## MEDIUM Findings

### AUDIT-06 — Unsynchronized Health Indicator State Variables
`AgentGuardHealthIndicator` uses plain `boolean` fields with public setters. Under concurrent access these lack memory-visibility guarantees. **Recommendation:** Use `volatile boolean` or `AtomicBoolean`.

### AUDIT-07 — CORS Fully Disabled
`cors(AbstractHttpConfigurer::disable)` is appropriate for the current single-origin deployment (SPA and API at the same origin) but must be re-evaluated if the dashboard is ever hosted separately.

### AUDIT-08 — `summarizeIncident()` Returns Static Data
The incident summary function ignores the `eventIds` parameter and returns the same `"customer_db"` and `"payment_api"` strings for every call. This is a mock stub and is documented in `LIMITATIONS.md`, but should emit a `log.warn` so it is visible in demo runs.

### AUDIT-09 — StaticRBAC Baseline Hardcodes One User ID
`STATIC_RBAC` allows only `usr_1001`. Since all attack scenarios use `usr_1001`, the baseline allows all of them — the FPR/FNR comparison is exaggerated. Should be documented explicitly in `EXPERIMENTS.md`.

---

## LOW Findings

### AUDIT-10 — `ENHANCED_CHECKS` Not Enforced
The risk engine outputs `ENHANCED_CHECKS` for medium risk, but the authorization pipeline has no enforcement for this decision level. It behaves identically to `ALLOW`. Document as a known gap.

### AUDIT-11 — `tsk_default` Default Task ID (Resolved)
Resolved as part of AUDIT-04 fix. Task ID is now required.

### AUDIT-12 — Unused OAuth2 Resource Server Dependency
`spring-boot-starter-oauth2-resource-server` is declared but unused. The application implements custom JWT validation. This adds ~4 unnecessary transitive dependencies.

### AUDIT-13 — MockLlmProviderAdapter.available Not Thread-Safe
The `available` field is a plain boolean. Safe in the current single-threaded test context but should be `volatile` or `AtomicBoolean` for correctness.

---

## Architecture Assessment (R1)

**Strengths:** Clean layered pipeline, correct `@Transactional` usage, server-side principal derivation, SHA-256 chained audit ledger.

**Weaknesses:** `AuthorizationEngineService.authorize()` performs 6 repository calls in a single transaction — potential serialization bottleneck. No optimistic locking (`@Version`) on `DynamicCapabilityGrantEntity` — concurrent invocation counter increments are theoretically raceable. `IdempotencyEngineService` uses PostgreSQL rather than the available Redis for caching.

## Security Assessment (R2)

**Strengths:** JWT constant-time comparison, `kid`-based key lookup, issuer/audience enforcement, expiry enforcement, IDOR protection, self-approval prohibition, single-use token replay protection, SHA-256 parameter binding.

**Remaining weaknesses:** Default JWT secret is a weak dev fallback — startup should assert it is overridden in production. CORS disabled — needs review if deployment topology changes.

## AI Integration Assessment (R3)

**Strengths:** LLM never authorizes tools, hallucination filter against DB catalog, prompt injection scanning, PII redaction before LLM input.

**Remaining weaknesses:** Prompt injection pattern covers only 5 phrases. `extractCapabilitiesFromText()` is a naive substring match, not NLP. `summarizeIncident()` is a stub (AUDIT-08). All AI functions use a mock provider.

---

## Post-Fix Test Results

After all fixes, regression test suite including new `FinalAuditRegressionTest` (7 tests):

```
Tests run: 103, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

---

## Remaining Limitations (Honest)

1. Prompt injection defense is keyword-based — adversarial paraphrasing will bypass it.
2. No real LLM integrated — all AI functions use a mock adapter.
3. Trajectory engine uses deterministic rule patterns — no learned behavioral models.
4. `ENHANCED_CHECKS` risk level has no enforcement path.
5. All tests are unit/integration — no E2E browser automation for the SPA.
6. No concurrency stress testing — invocation counter race is theoretically possible.
7. Research sample sizes are small — results require statistical validation.
8. NO_GOVERNANCE baseline now simulated (not a separate unprotected codebase).
