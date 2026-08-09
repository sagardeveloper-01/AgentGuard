package com.agentguard.approval;

import com.agentguard.approval.domain.ApprovalRequestEntity;
import com.agentguard.approval.dto.*;
import com.agentguard.approval.repository.ApprovalPolicyRepository;
import com.agentguard.approval.repository.ApprovalRequestRepository;
import com.agentguard.approval.service.ApprovalWorkflowService;
import com.agentguard.audit.service.AuditLedgerService;
import com.agentguard.security.principal.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class HitlApprovalWorkflowTest {

    @Mock private ApprovalRequestRepository approvalRequestRepository;
    @Mock private ApprovalPolicyRepository approvalPolicyRepository;
    @Mock private AuditLedgerService auditLedgerService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private ApprovalWorkflowService approvalWorkflowService;

    private UserPrincipal requesterUser;
    private UserPrincipal securityOfficer;
    private UserPrincipal regularUser;

    private final Map<String, ApprovalRequestEntity> inMemoryDb = new HashMap<>();

    @BeforeEach
    void setUp() {
        inMemoryDb.clear();

        approvalWorkflowService = new ApprovalWorkflowService(
                approvalRequestRepository, approvalPolicyRepository, objectMapper, auditLedgerService);

        requesterUser = new UserPrincipal("usr_requester", "requester@enterprise.com", "ROLE_USER");
        securityOfficer = new UserPrincipal("usr_security", "sec@enterprise.com", "ROLE_SECURITY_OFFICER");
        regularUser = new UserPrincipal("usr_regular", "regular@enterprise.com", "ROLE_USER");

        when(approvalRequestRepository.save(any())).thenAnswer(invocation -> {
            ApprovalRequestEntity entity = invocation.getArgument(0);
            inMemoryDb.put(entity.getRequestId(), entity);
            return entity;
        });

        when(approvalRequestRepository.findById(any())).thenAnswer(invocation -> {
            String id = invocation.getArgument(0);
            return Optional.ofNullable(inMemoryDb.get(id));
        });

        when(approvalRequestRepository.findByApprovalToken(any())).thenAnswer(invocation -> {
            String token = invocation.getArgument(0);
            return inMemoryDb.values().stream()
                    .filter(e -> token.equals(e.getApprovalToken()))
                    .findFirst();
        });
        when(approvalPolicyRepository.findByCapabilityName(any())).thenReturn(List.of());
    }

    @Test
    void test1_SuccessfulApprovalWorkflowAndCallback() {
        CreateApprovalRequest createReq = new CreateApprovalRequest(
                "agt_2002", "tsk_3003", "PaymentService", "payment.refund", "payment", "refund",
                Map.of("amount", 5000.0, "currency", "INR"), "HIGH", "High refund amount");

        ApprovalResponse created = approvalWorkflowService.createApprovalRequest(createReq, requesterUser);
        assertEquals("PENDING", created.status());

        // Security officer approves request
        ApprovalResponse approved = approvalWorkflowService.approveRequest(created.requestId(), securityOfficer, new ApprovalDecisionRequest(null));
        assertEquals("APPROVED", approved.status());
        assertNotNull(approved.approvalToken());
        assertFalse(approved.tokenUsed());

        // Tool Gateway executes callback using token
        ApprovalCallbackRequest callbackReq = new ApprovalCallbackRequest(
                approved.approvalToken(), created.requestId(), Map.of("amount", 5000.0, "currency", "INR"));

        ApprovalResponse consumed = approvalWorkflowService.validateAndConsumeApprovalToken(callbackReq);
        assertTrue(consumed.tokenUsed());
    }

    @Test
    void test2_SelfApprovalProhibitionBlocked() {
        CreateApprovalRequest createReq = new CreateApprovalRequest(
                "agt_2002", "tsk_3003", "PaymentService", "payment.refund", "payment", "refund",
                Map.of("amount", 5000.0), "HIGH", "High refund amount");

        ApprovalResponse created = approvalWorkflowService.createApprovalRequest(createReq, requesterUser);

        // Requester attempts to approve their own request -> BLOCKED
        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
                approvalWorkflowService.approveRequest(created.requestId(), requesterUser, new ApprovalDecisionRequest(null)));

        assertTrue(ex.getMessage().contains("Self-Approval Prohibition"));
    }

    @Test
    void test3_PrivilegeBoundaryRoleCheck() {
        CreateApprovalRequest createReq = new CreateApprovalRequest(
                "agt_2002", "tsk_3003", "PaymentService", "payment.refund", "payment", "refund",
                Map.of("amount", 5000.0), "HIGH", "High refund amount");

        ApprovalResponse created = approvalWorkflowService.createApprovalRequest(createReq, requesterUser);

        // Regular user without ROLE_SECURITY_OFFICER or ROLE_ADMIN attempts to approve -> BLOCKED
        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
                approvalWorkflowService.approveRequest(created.requestId(), regularUser, new ApprovalDecisionRequest(null)));

        assertTrue(ex.getMessage().contains("Privilege Boundary"));
    }

    @Test
    void test4_ParameterTamperingInvalidatesApproval() {
        CreateApprovalRequest createReq = new CreateApprovalRequest(
                "agt_2002", "tsk_3003", "PaymentService", "payment.refund", "payment", "refund",
                Map.of("amount", 5000.0), "HIGH", "High refund amount");

        ApprovalResponse created = approvalWorkflowService.createApprovalRequest(createReq, requesterUser);
        ApprovalResponse approved = approvalWorkflowService.approveRequest(created.requestId(), securityOfficer, new ApprovalDecisionRequest(null));

        // Attacker modifies amount from 5000 to 50000 after approval
        ApprovalCallbackRequest tamperedCallback = new ApprovalCallbackRequest(
                approved.approvalToken(), created.requestId(), Map.of("amount", 50000.0));

        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
                approvalWorkflowService.validateAndConsumeApprovalToken(tamperedCallback));

        assertTrue(ex.getMessage().contains("Parameter Tampering Detected"));
    }

    @Test
    void test5_SingleUseTokenReplayProtection() {
        CreateApprovalRequest createReq = new CreateApprovalRequest(
                "agt_2002", "tsk_3003", "PaymentService", "payment.refund", "payment", "refund",
                Map.of("amount", 5000.0), "HIGH", "High refund amount");

        ApprovalResponse created = approvalWorkflowService.createApprovalRequest(createReq, requesterUser);
        ApprovalResponse approved = approvalWorkflowService.approveRequest(created.requestId(), securityOfficer, new ApprovalDecisionRequest(null));

        ApprovalCallbackRequest callbackReq = new ApprovalCallbackRequest(
                approved.approvalToken(), created.requestId(), Map.of("amount", 5000.0));

        // First consumption succeeds
        approvalWorkflowService.validateAndConsumeApprovalToken(callbackReq);

        // Replaying same token fails immediately
        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
                approvalWorkflowService.validateAndConsumeApprovalToken(callbackReq));

        assertTrue(ex.getMessage().contains("Replay Protection"));
    }

    @Test
    void test6_RejectionPermanence() {
        CreateApprovalRequest createReq = new CreateApprovalRequest(
                "agt_2002", "tsk_3003", "PaymentService", "payment.refund", "payment", "refund",
                Map.of("amount", 5000.0), "HIGH", "High refund amount");

        ApprovalResponse created = approvalWorkflowService.createApprovalRequest(createReq, requesterUser);

        // Security officer rejects request
        ApprovalResponse rejected = approvalWorkflowService.rejectRequest(created.requestId(), securityOfficer, new ApprovalDecisionRequest("Risk too high"));
        assertEquals("REJECTED", rejected.status());

        // Subsequent approval attempt throws exception
        assertThrows(IllegalStateException.class, () ->
                approvalWorkflowService.approveRequest(created.requestId(), securityOfficer, new ApprovalDecisionRequest(null)));
    }

    @Test
    void test7_ExpiredApprovalRequestFails() {
        ApprovalRequestEntity expiredEntity = ApprovalRequestEntity.builder()
                .requestId("app_expired")
                .agentId("agt_2002")
                .userId("usr_requester")
                .taskId("tsk_3003")
                .toolId("PaymentService")
                .requestedCapability("payment.refund")
                .resource("payment")
                .action("refund")
                .parametersHash("empty_params")
                .status("APPROVED")
                .approvalToken("tok_expired")
                .expiresAt(Instant.now().minusSeconds(60)) // Expired 60s ago
                .tokenUsed(false)
                .build();

        inMemoryDb.put("app_expired", expiredEntity);

        ApprovalCallbackRequest callbackReq = new ApprovalCallbackRequest("tok_expired", "app_expired", Map.of());

        AccessDeniedException ex = assertThrows(AccessDeniedException.class, () ->
                approvalWorkflowService.validateAndConsumeApprovalToken(callbackReq));

        assertTrue(ex.getMessage().contains("expired"));
    }
}
