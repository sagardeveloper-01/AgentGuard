# AgentGuard REST API Specification

## 1. Protocol Standards & Conventions

AgentGuard REST APIs follow OpenAPI 3.0 standards, JSON UTF-8 communication, standard HTTP status codes, RFC 7807 Problem Details error responses, and OAuth2 Bearer token authentication.

### Global Headers
- `Authorization`: `Bearer <OAuth2_JWT_Token>` (Mandatory for all endpoints)
- `Content-Type`: `application/json`
- `Idempotency-Key`: `<UUID>` (Mandatory for state-mutating requests to prevent duplicate execution)
- `X-Correlation-ID`: `<UUID>` (Optional tracking correlation ID)

---

## 2. API Endpoints Specification

### A. Tool Execution Interception Gateway

#### `POST /api/v1/enforce`
Evaluates a tool execution request against capability scopes, ABAC policies, trajectory risk, and semantic LLM analysis.

**Request Schema (`EnforcementRequest`)**:
```json
{
  "agentId": "agt_8f9a2b1c",
  "userId": "usr_992a10b4",
  "taskId": "tsk_4a2d81f0",
  "toolName": "DATABASE_QUERY_TOOL",
  "actionType": "EXECUTE_QUERY",
  "parameters": {
    "query": "SELECT * FROM orders WHERE customer_id = 1001",
    "limit": 50
  }
}
```

**Response Schema (`EnforcementResponse`) - 200 OK**:
```json
{
  "decision": "ALLOW",
  "compositeRiskScore": 0.05,
  "explanation": "Action authorized by runtime enforcement gateway.",
  "approvalRequestId": null,
  "evaluationDetails": {
    "capabilityResult": {
      "allowed": true,
      "reason": "Tool invocation authorized by capability scope grant.",
      "remainingInvocations": 48
    },
    "policyResult": {
      "decision": "ALLOW",
      "matchedRuleId": null,
      "matchedPolicyId": null,
      "evaluatedRuleIds": ["rul_772b190a"]
    },
    "trajectoryResult": {
      "riskScore": 0.0,
      "riskCategory": "LOW",
      "flaggedPatterns": []
    },
    "llmResult": {
      "promptInjectionRiskScore": 0.0,
      "promptInjectionDetected": false
    }
  },
  "durationMicros": 1420
}
```

**Response Schema (`EnforcementResponse`) - 200 OK (Human Approval Required)**:
```json
{
  "decision": "REQUIRE_HUMAN_APPROVAL",
  "compositeRiskScore": 0.85,
  "explanation": "Action flagged for Human-in-the-Loop approval due to elevated risk. Approval ID: appr_90a1b2c3",
  "approvalRequestId": "appr_90a1b2c3",
  "evaluationDetails": { ... },
  "durationMicros": 2850
}
```

---

### B. Human-in-the-Loop (HITL) Approvals

#### `POST /api/v1/approval/callback`
Submits a human approver's decision for a suspended `ApprovalRequest`.

**Request Schema (`ApprovalCallbackRequest`)**:
```json
{
  "token": "raw_token_string_from_approver_notification",
  "decisionBy": "security_admin@enterprise.com",
  "approve": true
}
```

**Response Schema (`ApprovalDecisionResult`) - 200 OK**:
```json
{
  "success": true,
  "approvalId": "appr_90a1b2c3",
  "status": "APPROVED",
  "message": "Approval request successfully recorded as APPROVED"
}
```

---

### C. Agent Management

#### `POST /api/v1/agents`
Registers a new autonomous AI agent in the platform.

**Request Schema**:
```json
{
  "name": "Finance Analytics Bot",
  "agentType": "LANGCHAIN_TOOL_CALLER",
  "version": "1.2.0"
}
```

**Response Schema - 201 Created**:
```json
{
  "agentId": "agt_8f9a2b1c",
  "name": "Finance Analytics Bot",
  "agentType": "LANGCHAIN_TOOL_CALLER",
  "version": "1.2.0",
  "status": "ACTIVE",
  "createdAt": "2026-08-09T14:15:00Z"
}
```

---

### D. Task Context & Session Initializer

#### `POST /api/v1/tasks`
Initializes a new task execution session and binds it to an agent and user delegator.

**Request Schema**:
```json
{
  "agentId": "agt_8f9a2b1c",
  "userId": "usr_992a10b4",
  "taskName": "Quarterly Financial Audit",
  "goalDescription": "Query order tables and generate summary report",
  "sensitivityLevel": "HIGH"
}
```

**Response Schema - 201 Created**:
```json
{
  "taskId": "tsk_4a2d81f0",
  "sessionId": "ses_10a9c8b7",
  "status": "IN_PROGRESS",
  "createdAt": "2026-08-09T14:16:00Z"
}
```

---

### E. Dynamic Capability Grants

#### `POST /api/v1/capabilities`
Grants a time-bounded, tool-restricted capability scope to an active task session.

**Request Schema**:
```json
{
  "agentId": "agt_8f9a2b1c",
  "taskId": "tsk_4a2d81f0",
  "allowedTools": ["DATABASE_QUERY_TOOL", "SUMMARY_GENERATOR"],
  "maxInvocations": 50,
  "ttlSeconds": 3600
}
```

**Response Schema - 201 Created**:
```json
{
  "grantId": "cap_11a8b90c",
  "agentId": "agt_8f9a2b1c",
  "taskId": "tsk_4a2d81f0",
  "allowedTools": ["DATABASE_QUERY_TOOL", "SUMMARY_GENERATOR"],
  "maxInvocations": 50,
  "currentInvocations": 0,
  "expiresAt": "2026-08-09T15:16:00Z",
  "status": "ACTIVE"
}
```

---

### F. Trajectory History & Risk Analytics

#### `GET /api/v1/trajectory/{taskId}`
Fetches the ordered action sequence history for a task session.

**Response Schema - 200 OK**:
```json
{
  "taskId": "tsk_4a2d81f0",
  "totalEvents": 3,
  "events": [
    {
      "eventId": "evt_001",
      "toolName": "DATABASE_QUERY_TOOL",
      "actionType": "EXECUTE_QUERY",
      "riskScore": 0.0,
      "timestamp": "2026-08-09T14:17:00Z"
    }
  ]
}
```

---

### G. Cryptographic Audit Ledger

#### `GET /api/v1/audit/{taskId}`
Fetches the SHA-256 block-linked audit ledger entries for a task.

**Response Schema - 200 OK**:
```json
{
  "taskId": "tsk_4a2d81f0",
  "ledgerEntries": [
    {
      "auditId": 104,
      "entryHash": "4170afe29959c8b7...",
      "previousHash": "0000000000000000...",
      "agentId": "agt_8f9a2b1c",
      "decision": "ALLOW",
      "riskScore": 0.05,
      "timestamp": "2026-08-09T14:17:01Z"
    }
  ]
}
```

---

## 3. Standard Error Format (RFC 7807 Problem Details)

All API errors return standardized JSON bodies compliant with RFC 7807:

```json
{
  "type": "https://agentguard.com/errors/capability-exceeded",
  "title": "Capability Scope Exceeded",
  "status": 403,
  "detail": "Maximum allowed tool invocations (50/50) exceeded for this task scope.",
  "instance": "/api/v1/enforce",
  "timestamp": "2026-08-09T14:18:00Z"
}
```
