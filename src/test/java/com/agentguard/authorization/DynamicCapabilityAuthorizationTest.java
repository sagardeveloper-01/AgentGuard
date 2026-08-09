package com.agentguard.authorization;

import com.agentguard.audit.service.AuditLedgerService;
import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.authorization.dto.AuthorizationResult;
import com.agentguard.authorization.service.AuthorizationEngineService;
import com.agentguard.capabilities.domain.CapabilityCatalogEntity;
import com.agentguard.capabilities.domain.DynamicCapabilityGrantEntity;
import com.agentguard.capabilities.repository.CapabilityCatalogRepository;
import com.agentguard.capabilities.repository.DynamicCapabilityGrantRepository;
import com.agentguard.capabilities.service.ParameterConstraintEvaluator;
import com.agentguard.identity.domain.AgentEntity;
import com.agentguard.identity.domain.TaskContextEntity;
import com.agentguard.identity.domain.UserEntity;
import com.agentguard.identity.repository.AgentRepository;
import com.agentguard.identity.repository.TaskContextRepository;
import com.agentguard.identity.repository.UserRepository;
import com.agentguard.policy.service.PolicyEvaluationResult;
import com.agentguard.policy.service.PolicyEvaluator;
import com.agentguard.risk.service.ExplainableRiskEngine;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DynamicCapabilityAuthorizationTest {

    @Mock private UserRepository userRepository;
    @Mock private AgentRepository agentRepository;
    @Mock private TaskContextRepository taskContextRepository;
    @Mock private CapabilityCatalogRepository capabilityCatalogRepository;
    @Mock private DynamicCapabilityGrantRepository dynamicCapabilityGrantRepository;
    @Mock private PolicyEvaluator policyEvaluator;
    @Mock private ExplainableRiskEngine explainableRiskEngine;
    @Mock private AuditLedgerService auditLedgerService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private ParameterConstraintEvaluator parameterConstraintEvaluator;
    private AuthorizationEngineService authorizationEngineService;

    private UserEntity activeUser;
    private AgentEntity activeAgent;
    private TaskContextEntity activeTask;
    private CapabilityCatalogEntity paymentRefundCapability;

    @BeforeEach
    void setUp() {
        parameterConstraintEvaluator = new ParameterConstraintEvaluator(objectMapper);
        authorizationEngineService = new AuthorizationEngineService(
                userRepository, agentRepository, taskContextRepository,
                capabilityCatalogRepository, dynamicCapabilityGrantRepository,
                parameterConstraintEvaluator, policyEvaluator, explainableRiskEngine, auditLedgerService);

        activeUser = UserEntity.builder()
                .userId("usr_1001")
                .email("alice@enterprise.com")
                .status("ACTIVE")
                .build();

        activeAgent = AgentEntity.builder()
                .agentId("agt_2002")
                .ownerUserId("usr_1001")
                .status("ACTIVE")
                .build();

        activeTask = TaskContextEntity.builder()
                .taskId("tsk_3003")
                .taskName("Customer Refund Processing")
                .goalDescription("Process refund for order 101")
                .status("IN_PROGRESS")
                .build();

        paymentRefundCapability = CapabilityCatalogEntity.builder()
                .capabilityName("payment.refund")
                .resourceType("payment")
                .action("refund")
                .sensitivity("HIGH")
                .requiresApproval(false)
                .build();
    }

    private void mockActiveDefaults() {
        when(userRepository.findById("usr_1001")).thenReturn(Optional.of(activeUser));
        when(agentRepository.findById("agt_2002")).thenReturn(Optional.of(activeAgent));
        when(taskContextRepository.findByTaskId("tsk_3003")).thenReturn(Optional.of(activeTask));
        when(capabilityCatalogRepository.findByCapabilityName("payment.refund")).thenReturn(Optional.of(paymentRefundCapability));
        when(explainableRiskEngine.evaluateRisk(any())).thenReturn(
                new com.agentguard.risk.dto.RiskAssessment("risk-1", 0.0, "LOW", "ALLOW", List.of(), "Low risk", 10));
    }

    @Test
    void test1_ValidCapability_ReturnsAllow() {
        mockActiveDefaults();
        DynamicCapabilityGrantEntity validGrant = DynamicCapabilityGrantEntity.builder()
                .grantId("grant-101")
                .agentId("agt_2002")
                .userId("usr_1001")
                .taskId("tsk_3003")
                .capabilityName("payment.refund")
                .parameterConstraintsJson("{\"maxAmount\": 1000, \"currency\": \"INR\"}")
                .maxInvocations(10)
                .currentInvocations(2)
                .expiresAt(Instant.now().plus(1, ChronoUnit.HOURS))
                .status("ACTIVE")
                .build();

        when(dynamicCapabilityGrantRepository.findByAgentIdAndTaskIdAndCapabilityNameAndStatus("agt_2002", "tsk_3003", "payment.refund", "ACTIVE"))
                .thenReturn(Optional.of(validGrant));
        when(policyEvaluator.evaluate(any())).thenReturn(PolicyEvaluationResult.allowDefault(List.of(), 10));

        AuthorizationContext context = new AuthorizationContext(
                "agt_2002", "usr_1001", "tsk_3003", "payment.refund", "payment", "refund",
                Map.of("amount", 500, "currency", "INR"), Instant.now(), null);

        AuthorizationResult result = authorizationEngineService.authorize(context);

        assertEquals("ALLOW", result.decision());
        assertFalse(result.approvalRequirement());
        assertTrue(result.denials().isEmpty());
    }

    @Test
    void test2_MissingCapability_ReturnsDeny() {
        mockActiveDefaults();
        when(dynamicCapabilityGrantRepository.findByAgentIdAndTaskIdAndCapabilityNameAndStatus("agt_2002", "tsk_3003", "payment.refund", "ACTIVE"))
                .thenReturn(Optional.empty());

        AuthorizationContext context = new AuthorizationContext(
                "agt_2002", "usr_1001", "tsk_3003", "payment.refund", "payment", "refund",
                Map.of("amount", 500), Instant.now(), null);

        AuthorizationResult result = authorizationEngineService.authorize(context);

        assertEquals("DENY", result.decision());
        assertTrue(result.explanation().contains("Missing capability grant"));
    }

    @Test
    void test3_ExpiredCapability_ReturnsDeny() {
        mockActiveDefaults();
        DynamicCapabilityGrantEntity expiredGrant = DynamicCapabilityGrantEntity.builder()
                .grantId("grant-102")
                .agentId("agt_2002")
                .userId("usr_1001")
                .taskId("tsk_3003")
                .capabilityName("payment.refund")
                .expiresAt(Instant.now().minus(10, ChronoUnit.MINUTES))
                .status("ACTIVE")
                .build();

        when(dynamicCapabilityGrantRepository.findByAgentIdAndTaskIdAndCapabilityNameAndStatus("agt_2002", "tsk_3003", "payment.refund", "ACTIVE"))
                .thenReturn(Optional.of(expiredGrant));

        AuthorizationContext context = new AuthorizationContext(
                "agt_2002", "usr_1001", "tsk_3003", "payment.refund", "payment", "refund",
                Map.of("amount", 500), Instant.now(), null);

        AuthorizationResult result = authorizationEngineService.authorize(context);

        assertEquals("DENY", result.decision());
        assertTrue(result.explanation().contains("expired"));
        assertEquals("EXPIRED", expiredGrant.getStatus());
    }

    @Test
    void test4_RevokedCapability_ReturnsDeny() {
        mockActiveDefaults();
        when(dynamicCapabilityGrantRepository.findByAgentIdAndTaskIdAndCapabilityNameAndStatus("agt_2002", "tsk_3003", "payment.refund", "ACTIVE"))
                .thenReturn(Optional.empty());

        AuthorizationContext context = new AuthorizationContext(
                "agt_2002", "usr_1001", "tsk_3003", "payment.refund", "payment", "refund",
                Map.of("amount", 500), Instant.now(), null);

        AuthorizationResult result = authorizationEngineService.authorize(context);

        assertEquals("DENY", result.decision());
    }

    @Test
    void test5_WrongTask_ReturnsDeny() {
        mockActiveDefaults();
        when(dynamicCapabilityGrantRepository.findByAgentIdAndTaskIdAndCapabilityNameAndStatus("agt_2002", "tsk_OTHER", "payment.refund", "ACTIVE"))
                .thenReturn(Optional.empty());

        AuthorizationContext context = new AuthorizationContext(
                "agt_2002", "usr_1001", "tsk_OTHER", "payment.refund", "payment", "refund",
                Map.of("amount", 500), Instant.now(), null);

        AuthorizationResult result = authorizationEngineService.authorize(context);

        assertEquals("DENY", result.decision());
    }

    @Test
    void test6_WrongResource_ReturnsDeny() {
        mockActiveDefaults();
        DynamicCapabilityGrantEntity validGrant = DynamicCapabilityGrantEntity.builder()
                .grantId("grant-101").agentId("agt_2002").userId("usr_1001").taskId("tsk_3003").capabilityName("payment.refund")
                .expiresAt(Instant.now().plus(1, ChronoUnit.HOURS)).status("ACTIVE").build();

        when(dynamicCapabilityGrantRepository.findByAgentIdAndTaskIdAndCapabilityNameAndStatus("agt_2002", "tsk_3003", "payment.refund", "ACTIVE"))
                .thenReturn(Optional.of(validGrant));

        AuthorizationContext context = new AuthorizationContext(
                "agt_2002", "usr_1001", "tsk_3003", "payment.refund", "WRONG_RESOURCE_TYPE", "refund",
                Map.of("amount", 500), Instant.now(), null);

        AuthorizationResult result = authorizationEngineService.authorize(context);

        assertEquals("DENY", result.decision());
        assertTrue(result.explanation().contains("Resource mismatch"));
    }

    @Test
    void test7_AmountAboveLimit_ReturnsDeny() {
        mockActiveDefaults();
        DynamicCapabilityGrantEntity grantWith1000Limit = DynamicCapabilityGrantEntity.builder()
                .grantId("grant-103")
                .agentId("agt_2002")
                .userId("usr_1001")
                .taskId("tsk_3003")
                .capabilityName("payment.refund")
                .parameterConstraintsJson("{\"maxAmount\": 1000}")
                .expiresAt(Instant.now().plus(1, ChronoUnit.HOURS))
                .status("ACTIVE")
                .build();

        when(dynamicCapabilityGrantRepository.findByAgentIdAndTaskIdAndCapabilityNameAndStatus("agt_2002", "tsk_3003", "payment.refund", "ACTIVE"))
                .thenReturn(Optional.of(grantWith1000Limit));

        // Request amount is 5000 (exceeds 1000 limit!)
        AuthorizationContext context = new AuthorizationContext(
                "agt_2002", "usr_1001", "tsk_3003", "payment.refund", "payment", "refund",
                Map.of("amount", 5000), Instant.now(), null);

        AuthorizationResult result = authorizationEngineService.authorize(context);

        assertEquals("DENY", result.decision());
        assertTrue(result.explanation().contains("exceeds maximum allowed capability limit"));
    }

    @Test
    void test8_ExplicitDenyOverridesAllow_ReturnsDeny() {
        mockActiveDefaults();
        DynamicCapabilityGrantEntity validGrant = DynamicCapabilityGrantEntity.builder()
                .grantId("grant-101").agentId("agt_2002").userId("usr_1001").taskId("tsk_3003").capabilityName("payment.refund")
                .expiresAt(Instant.now().plus(1, ChronoUnit.HOURS)).status("ACTIVE").build();

        when(dynamicCapabilityGrantRepository.findByAgentIdAndTaskIdAndCapabilityNameAndStatus("agt_2002", "tsk_3003", "payment.refund", "ACTIVE"))
                .thenReturn(Optional.of(validGrant));
        when(policyEvaluator.evaluate(any())).thenReturn(PolicyEvaluationResult.hit("DENY", "rule-deny", "policy-1", "Forbidden transaction time", List.of("rule-deny"), 20));

        AuthorizationContext context = new AuthorizationContext(
                "agt_2002", "usr_1001", "tsk_3003", "payment.refund", "payment", "refund",
                Map.of("amount", 100), Instant.now(), null);

        AuthorizationResult result = authorizationEngineService.authorize(context);

        assertEquals("DENY", result.decision());
        assertTrue(result.explanation().contains("Explicit policy deny overrides allow"));
    }

    @Test
    void test9_ApprovalThreshold_ReturnsRequireApproval() {
        paymentRefundCapability.setRequiresApproval(true);
        mockActiveDefaults();

        DynamicCapabilityGrantEntity validGrant = DynamicCapabilityGrantEntity.builder()
                .grantId("grant-101").agentId("agt_2002").userId("usr_1001").taskId("tsk_3003").capabilityName("payment.refund")
                .expiresAt(Instant.now().plus(1, ChronoUnit.HOURS)).status("ACTIVE").build();

        when(dynamicCapabilityGrantRepository.findByAgentIdAndTaskIdAndCapabilityNameAndStatus("agt_2002", "tsk_3003", "payment.refund", "ACTIVE"))
                .thenReturn(Optional.of(validGrant));
        when(policyEvaluator.evaluate(any())).thenReturn(PolicyEvaluationResult.allowDefault(List.of(), 10));

        AuthorizationContext context = new AuthorizationContext(
                "agt_2002", "usr_1001", "tsk_3003", "payment.refund", "payment", "refund",
                Map.of("amount", 100), Instant.now(), null);

        AuthorizationResult result = authorizationEngineService.authorize(context);

        assertEquals("REQUIRE_APPROVAL", result.decision());
        assertTrue(result.approvalRequirement());
    }

    @Test
    void test10_UnauthorizedUser_ReturnsDeny() {
        when(userRepository.findById("usr_INACTIVE")).thenReturn(Optional.empty());

        AuthorizationContext context = new AuthorizationContext(
                "agt_2002", "usr_INACTIVE", "tsk_3003", "payment.refund", "payment", "refund",
                Map.of("amount", 100), Instant.now(), null);

        AuthorizationResult result = authorizationEngineService.authorize(context);

        assertEquals("DENY", result.decision());
        assertTrue(result.explanation().contains("User principal is invalid"));
    }

    @Test
    void test11_CapabilityBelongingToAnotherAgent_ReturnsDeny() {
        AgentEntity agentB = AgentEntity.builder().agentId("agt_OTHER").ownerUserId("usr_OTHER").status("ACTIVE").build();
        when(userRepository.findById("usr_1001")).thenReturn(Optional.of(activeUser));
        when(agentRepository.findById("agt_OTHER")).thenReturn(Optional.of(agentB));

        AuthorizationContext context = new AuthorizationContext(
                "agt_OTHER", "usr_1001", "tsk_3003", "payment.refund", "payment", "refund",
                Map.of("amount", 100), Instant.now(), null);

        AuthorizationResult result = authorizationEngineService.authorize(context);

        assertEquals("DENY", result.decision());
        assertTrue(result.explanation().contains("ownership mismatch"));
    }

    @Test
    void test12_ConcurrentCapabilityRevocation_ReturnsDeny() {
        mockActiveDefaults();
        DynamicCapabilityGrantEntity revokedGrant = DynamicCapabilityGrantEntity.builder()
                .grantId("grant-revoked").agentId("agt_2002").userId("usr_1001").taskId("tsk_3003").capabilityName("payment.refund")
                .status("REVOKED").build();

        when(dynamicCapabilityGrantRepository.findByAgentIdAndTaskIdAndCapabilityNameAndStatus("agt_2002", "tsk_3003", "payment.refund", "ACTIVE"))
                .thenReturn(Optional.empty());

        AuthorizationContext context = new AuthorizationContext(
                "agt_2002", "usr_1001", "tsk_3003", "payment.refund", "payment", "refund",
                Map.of("amount", 100), Instant.now(), null);

        AuthorizationResult result = authorizationEngineService.authorize(context);

        assertEquals("DENY", result.decision());
    }

    @Test
    void test13_ExpiredTask_ReturnsDeny() {
        activeTask.setStatus("COMPLETED");
        when(userRepository.findById("usr_1001")).thenReturn(Optional.of(activeUser));
        when(agentRepository.findById("agt_2002")).thenReturn(Optional.of(activeAgent));
        when(taskContextRepository.findByTaskId("tsk_3003")).thenReturn(Optional.of(activeTask));

        AuthorizationContext context = new AuthorizationContext(
                "agt_2002", "usr_1001", "tsk_3003", "payment.refund", "payment", "refund",
                Map.of("amount", 100), Instant.now(), null);

        AuthorizationResult result = authorizationEngineService.authorize(context);

        assertEquals("DENY", result.decision());
        assertTrue(result.explanation().contains("Task scope is inactive or expired"));
    }

    @Test
    void test14_MalformedParameters_ReturnsDeny() {
        mockActiveDefaults();
        DynamicCapabilityGrantEntity grantWithConstraints = DynamicCapabilityGrantEntity.builder()
                .grantId("grant-104").agentId("agt_2002").userId("usr_1001").taskId("tsk_3003").capabilityName("payment.refund")
                .parameterConstraintsJson("{\"maxAmount\": 1000}")
                .expiresAt(Instant.now().plus(1, ChronoUnit.HOURS)).status("ACTIVE").build();

        when(dynamicCapabilityGrantRepository.findByAgentIdAndTaskIdAndCapabilityNameAndStatus("agt_2002", "tsk_3003", "payment.refund", "ACTIVE"))
                .thenReturn(Optional.of(grantWithConstraints));

        // Missing required 'amount' parameter
        AuthorizationContext context = new AuthorizationContext(
                "agt_2002", "usr_1001", "tsk_3003", "payment.refund", "payment", "refund",
                Map.of("wrongParam", "abc"), Instant.now(), null);

        AuthorizationResult result = authorizationEngineService.authorize(context);

        assertEquals("DENY", result.decision());
        assertTrue(result.explanation().contains("Parameter constraint violation"));
    }
}
