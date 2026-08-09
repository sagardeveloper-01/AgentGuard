package com.agentguard.enforcement;

import com.agentguard.approval.dto.ApprovalResponse;
import java.time.Instant;
import com.agentguard.approval.service.ApprovalWorkflowService;
import com.agentguard.audit.service.AuditLedgerService;
import com.agentguard.enforcement.dto.EnforcementRequest;
import com.agentguard.enforcement.dto.EnforcementResponse;
import com.agentguard.enforcement.service.EnforcementEngine;
import com.agentguard.identity.repository.TaskContextRepository;
import com.agentguard.llm.LlmAdvisoryResult;
import com.agentguard.llm.LlmSecurityAssister;
import com.agentguard.policy.service.*;
import com.agentguard.trajectory.service.TrajectoryEngine;
import com.agentguard.trajectory.service.TrajectoryRiskResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class EnforcementEngineTest {

    @Mock private CapabilityScopeService capabilityScopeService;
    @Mock private PolicyEvaluator policyEvaluator;
    @Mock private TrajectoryEngine trajectoryEngine;
    @Mock private LlmSecurityAssister llmSecurityAssister;
    @Mock private ApprovalWorkflowService approvalWorkflowService;
    @Mock private AuditLedgerService auditLedgerService;
    @Mock private TaskContextRepository taskContextRepository;

    private EnforcementEngine enforcementEngine;
    private EnforcementRequest sampleRequest;

    @BeforeEach
    void setUp() {
        enforcementEngine = new EnforcementEngine(
                capabilityScopeService, policyEvaluator, trajectoryEngine,
                llmSecurityAssister, approvalWorkflowService, auditLedgerService, taskContextRepository);
        sampleRequest = new EnforcementRequest("agent-1", "user-1", "task-1", "HTTP_GET", "READ", Map.of());
    }

    @Test
    void testCapabilityScopeViolationReturnsDeny() {
        when(capabilityScopeService.validateAndConsumeCapability(anyString(), anyString(), anyString()))
                .thenReturn(CapabilityResult.denied("Tool HTTP_GET not granted."));

        EnforcementResponse response = enforcementEngine.enforce(sampleRequest);

        assertEquals("DENY", response.decision());
        assertTrue(response.explanation().contains("Capability grant check failed"));
    }

    @Test
    void testPolicyDenyReturnsDeny() {
        when(capabilityScopeService.validateAndConsumeCapability(anyString(), anyString(), anyString()))
                .thenReturn(CapabilityResult.granted(10));
        when(policyEvaluator.evaluate(any(PolicyEvaluationContext.class)))
                .thenReturn(PolicyEvaluationResult.hit("DENY", "r1", "p1", "Forbidden tool action", List.of("r1"), 100));

        EnforcementResponse response = enforcementEngine.enforce(sampleRequest);

        assertEquals("DENY", response.decision());
        assertTrue(response.explanation().contains("Deterministic policy rule violation"));
    }

    @Test
    void testNormalRequestReturnsAllow() {
        when(capabilityScopeService.validateAndConsumeCapability(anyString(), anyString(), anyString()))
                .thenReturn(CapabilityResult.granted(10));
        when(policyEvaluator.evaluate(any(PolicyEvaluationContext.class)))
                .thenReturn(PolicyEvaluationResult.allowDefault(List.of(), 50));
        when(trajectoryEngine.recordAndAnalyze(anyString(), anyString(), anyString(), anyString(), any()))
                .thenReturn(TrajectoryRiskResult.low());
        when(llmSecurityAssister.analyze(anyString(), anyString(), anyString(), any()))
                .thenReturn(LlmAdvisoryResult.benign());

        EnforcementResponse response = enforcementEngine.enforce(sampleRequest);

        assertEquals("ALLOW", response.decision());
        assertEquals(0.0, response.compositeRiskScore());
        assertNull(response.approvalRequestId());
    }

    @Test
    void testHighRiskTriggersHumanApproval() {
        when(capabilityScopeService.validateAndConsumeCapability(anyString(), anyString(), anyString()))
                .thenReturn(CapabilityResult.granted(10));
        when(policyEvaluator.evaluate(any(PolicyEvaluationContext.class)))
                .thenReturn(PolicyEvaluationResult.allowDefault(List.of(), 50));
        when(trajectoryEngine.recordAndAnalyze(anyString(), anyString(), anyString(), anyString(), any()))
                .thenReturn(new TrajectoryRiskResult(0.85, "CRITICAL", List.of("Exfiltration pattern"), "High risk sequence"));
        when(llmSecurityAssister.analyze(anyString(), anyString(), anyString(), any()))
                .thenReturn(LlmAdvisoryResult.benign());

        ApprovalResponse approvalResp = new ApprovalResponse(
                "appr-999", "agent-1", "user-1", "task-1", "HTTP_GET", "HTTP_GET.read", "http_get", "read",
                "HIGH", "Flagged for approval", "PENDING", Instant.now().plusSeconds(900), null, null, null, false, Instant.now());
        when(approvalWorkflowService.createApprovalRequest(any(), any()))
                .thenReturn(approvalResp);

        EnforcementResponse response = enforcementEngine.enforce(sampleRequest);

        assertEquals("REQUIRE_HUMAN_APPROVAL", response.decision());
        assertEquals("appr-999", response.approvalRequestId());
        assertTrue(response.compositeRiskScore() >= 0.7);
    }
}
