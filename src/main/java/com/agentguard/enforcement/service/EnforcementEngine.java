package com.agentguard.enforcement.service;

import com.agentguard.approval.dto.CreateApprovalRequest;
import com.agentguard.approval.dto.ApprovalResponse;
import com.agentguard.approval.service.ApprovalWorkflowService;
import com.agentguard.security.principal.UserPrincipal;
import com.agentguard.audit.service.AuditLedgerService;
import com.agentguard.enforcement.dto.EnforcementRequest;
import com.agentguard.enforcement.dto.EnforcementResponse;
import com.agentguard.identity.repository.TaskContextRepository;
import com.agentguard.llm.LlmAdvisoryResult;
import com.agentguard.llm.LlmSecurityAssister;
import com.agentguard.policy.service.*;
import com.agentguard.trajectory.service.TrajectoryEngine;
import com.agentguard.trajectory.service.TrajectoryRiskResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

@Service
public class EnforcementEngine {

    private static final Logger log = LoggerFactory.getLogger(EnforcementEngine.class);

    private final CapabilityScopeService capabilityScopeService;
    private final PolicyEvaluator policyEvaluator;
    private final TrajectoryEngine trajectoryEngine;
    private final LlmSecurityAssister llmSecurityAssister;
    private final ApprovalWorkflowService approvalWorkflowService;
    private final AuditLedgerService auditLedgerService;
    private final TaskContextRepository taskContextRepository;

    public EnforcementEngine(CapabilityScopeService capabilityScopeService,
                             PolicyEvaluator policyEvaluator,
                             TrajectoryEngine trajectoryEngine,
                             LlmSecurityAssister llmSecurityAssister,
                             ApprovalWorkflowService approvalWorkflowService,
                             AuditLedgerService auditLedgerService,
                             TaskContextRepository taskContextRepository) {
        this.capabilityScopeService = capabilityScopeService;
        this.policyEvaluator = policyEvaluator;
        this.trajectoryEngine = trajectoryEngine;
        this.llmSecurityAssister = llmSecurityAssister;
        this.approvalWorkflowService = approvalWorkflowService;
        this.auditLedgerService = auditLedgerService;
        this.taskContextRepository = taskContextRepository;
    }

    public EnforcementResponse enforce(EnforcementRequest request) {
        long startTime = System.nanoTime();
        Map<String, Object> details = new HashMap<>();

        try {
            CapabilityResult capResult = capabilityScopeService.validateAndConsumeCapability(
                    request.agentId(), request.taskId(), request.toolName());

            details.put("capabilityResult", capResult);

            if (!capResult.allowed()) {
                long durationMicros = (System.nanoTime() - startTime) / 1000;
                auditLedgerService.recordAuditEntry(
                        request.agentId(), request.userId(), request.taskId(),
                        request.toolName(), request.actionType(), "DENY", 1.0, details);
                return EnforcementResponse.deny("DENY: Capability grant check failed. " + capResult.reason(), details, durationMicros);
            }

            PolicyEvaluationContext policyContext = new PolicyEvaluationContext(
                    request.agentId(), request.userId(), request.taskId(),
                    request.toolName(), request.actionType(), request.parameters());

            PolicyEvaluationResult policyResult = policyEvaluator.evaluate(policyContext);
            details.put("policyResult", policyResult);

            if ("DENY".equalsIgnoreCase(policyResult.decision())) {
                long durationMicros = (System.nanoTime() - startTime) / 1000;
                auditLedgerService.recordAuditEntry(
                        request.agentId(), request.userId(), request.taskId(),
                        request.toolName(), request.actionType(), "DENY", 1.0, details);
                return EnforcementResponse.deny("DENY: Deterministic policy rule violation. " + policyResult.explanation(), details, durationMicros);
            }

            TrajectoryRiskResult trajectoryResult = trajectoryEngine.recordAndAnalyze(
                    request.taskId(), request.agentId(), request.toolName(), request.actionType(), request.parameters());
            details.put("trajectoryResult", trajectoryResult);

            String goalDesc = taskContextRepository.findByTaskId(request.taskId())
                    .map(tc -> tc.getGoalDescription())
                    .orElse("Standard agent tool execution");

            LlmAdvisoryResult llmResult = llmSecurityAssister.analyze(
                    goalDesc, request.toolName(), request.actionType(), request.parameters());
            details.put("llmResult", llmResult);

            double compositeRiskScore = Math.max(trajectoryResult.riskScore(), llmResult.promptInjectionRiskScore());
            details.put("compositeRiskScore", compositeRiskScore);

            String finalDecision = "ALLOW";
            String approvalId = null;
            String explanation = "Action authorized by runtime enforcement gateway.";

            boolean policyRequiresApproval = "REQUIRE_HUMAN_APPROVAL".equalsIgnoreCase(policyResult.decision());
            boolean riskRequiresApproval = compositeRiskScore >= 0.7;

            if (policyRequiresApproval || riskRequiresApproval) {
                finalDecision = "REQUIRE_HUMAN_APPROVAL";
                UserPrincipal currentUser = new UserPrincipal(request.userId(), request.userId() + "@enterprise.com", "ROLE_USER");
                CreateApprovalRequest createReq = new CreateApprovalRequest(
                        request.agentId(), request.taskId(), request.toolName(),
                        request.toolName() + "." + request.actionType().toLowerCase(),
                        request.toolName().toLowerCase(), request.actionType(),
                        request.parameters(), "HIGH", "Action flagged for HITL approval");
                ApprovalResponse approvalResp = approvalWorkflowService.createApprovalRequest(createReq, currentUser);
                approvalId = approvalResp.requestId();
                explanation = "Action flagged for Human-in-the-Loop approval due to elevated risk or policy requirement. Approval ID: " + approvalId;
            }

            long durationMicros = (System.nanoTime() - startTime) / 1000;

            auditLedgerService.recordAuditEntry(
                    request.agentId(), request.userId(), request.taskId(),
                    request.toolName(), request.actionType(), finalDecision, compositeRiskScore, details);

            log.info("Enforcement Decision: [{}] for agent {} on tool {} (risk={})",
                    finalDecision, request.agentId(), request.toolName(), compositeRiskScore);

            return new EnforcementResponse(finalDecision, compositeRiskScore, explanation, approvalId, details, durationMicros);

        } catch (Exception e) {
            log.error("Unhandled exception in EnforcementEngine. Executing FAIL-CLOSED DENY posture.", e);
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            details.put("error", e.getMessage());

            auditLedgerService.recordAuditEntry(
                    request.agentId(), request.userId(), request.taskId(),
                    request.toolName(), request.actionType(), "DENY", 1.0, details);

            return EnforcementResponse.deny("DENY: Internal enforcement system error. Security fail-closed triggered.", details, durationMicros);
        }
    }
}
