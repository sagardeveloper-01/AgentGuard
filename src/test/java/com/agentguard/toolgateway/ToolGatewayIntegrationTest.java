package com.agentguard.toolgateway;

import com.agentguard.audit.service.AuditLedgerService;
import com.agentguard.authorization.dto.AuthorizationResult;
import com.agentguard.authorization.service.AuthorizationEngineService;
import com.agentguard.security.principal.AgentPrincipal;
import com.agentguard.toolgateway.adapters.CustomerServiceAdapter;
import com.agentguard.toolgateway.adapters.EmailServiceAdapter;
import com.agentguard.toolgateway.adapters.OrderServiceAdapter;
import com.agentguard.toolgateway.adapters.PaymentServiceAdapter;
import com.agentguard.toolgateway.adapters.ToolAdapterRegistry;
import com.agentguard.toolgateway.domain.GatewayIdempotencyRecordEntity;
import com.agentguard.toolgateway.dto.ToolExecutionRequest;
import com.agentguard.toolgateway.dto.ToolExecutionResponse;
import com.agentguard.toolgateway.repository.GatewayIdempotencyRecordRepository;
import com.agentguard.toolgateway.service.IdempotencyEngineService;
import com.agentguard.toolgateway.service.ToolGatewayService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ToolGatewayIntegrationTest {

    @Mock private GatewayIdempotencyRecordRepository idempotencyRecordRepository;
    @Mock private AuthorizationEngineService authorizationEngineService;
    @Mock private AuditLedgerService auditLedgerService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private IdempotencyEngineService idempotencyEngineService;
    private ToolAdapterRegistry toolAdapterRegistry;
    private ToolGatewayService toolGatewayService;

    private AgentPrincipal agentPrincipal;
    private Authentication agentAuth;

    @BeforeEach
    void setUp() {
        idempotencyEngineService = new IdempotencyEngineService(idempotencyRecordRepository, objectMapper);

        PaymentServiceAdapter paymentServiceAdapter = new PaymentServiceAdapter();
        CustomerServiceAdapter customerServiceAdapter = new CustomerServiceAdapter();
        OrderServiceAdapter orderServiceAdapter = new OrderServiceAdapter();
        EmailServiceAdapter emailServiceAdapter = new EmailServiceAdapter();

        toolAdapterRegistry = new ToolAdapterRegistry(List.of(
                paymentServiceAdapter, customerServiceAdapter, orderServiceAdapter, emailServiceAdapter));

        toolGatewayService = new ToolGatewayService(
                idempotencyEngineService, authorizationEngineService, toolAdapterRegistry, auditLedgerService);

        agentPrincipal = new AgentPrincipal("agt_2002", "usr_1001", "ROLE_AGENT");
        agentAuth = new UsernamePasswordAuthenticationToken(agentPrincipal, null, agentPrincipal.getAuthorities());
    }

    @Test
    void test1_SuccessfulGatewayProxyExecution() {
        when(authorizationEngineService.authorize(any())).thenReturn(
                new AuthorizationResult("ALLOW", List.of("policy-1"), List.of("cap-1"), List.of(), List.of(), List.of(), false, "Authorized", 100));

        ToolExecutionRequest request = new ToolExecutionRequest(
                "req_001", "PaymentService", "payment.refund", "payment", "refund",
                Map.of("amount", 500.0, "currency", "INR"), Instant.now(), "idem_key_001", "corr_001");

        ToolExecutionResponse response = toolGatewayService.executeTool(request, "tsk_3003", agentAuth);

        assertNotNull(response);
        assertEquals("SUCCESS", response.status());
        assertEquals("ALLOW", response.decision());
        assertNotNull(response.downstreamPayload());
        assertEquals("PROCESSED", response.downstreamPayload().get("status"));
        assertEquals(500.0, response.downstreamPayload().get("refundedAmount"));

        // Verify cryptographic audit event recorded
        verify(auditLedgerService, times(1)).recordAuditEntry(
                eq("agt_2002"), eq("usr_1001"), eq("tsk_3003"), eq("payment.refund"), eq("refund"), eq("SUCCESS"), eq(0.0), any());
    }

    @Test
    void test2_IdempotencyReplayProtection() throws Exception {
        ToolExecutionResponse originalResponse = new ToolExecutionResponse(
                "req_001", "exec_cached", "SUCCESS", "ALLOW",
                Map.of("refundId", "rfnd_cached", "status", "PROCESSED"), "Cached response", 50);

        String cachedJson = objectMapper.writeValueAsString(originalResponse);

        GatewayIdempotencyRecordEntity cachedRecord = GatewayIdempotencyRecordEntity.builder()
                .idempotencyKey("idem_key_001")
                .requestId("req_001")
                .agentId("agt_2002")
                .userId("usr_1001")
                .taskId("tsk_3003")
                .toolId("PaymentService")
                .responsePayloadJson(cachedJson)
                .expiresAt(Instant.now().plusSeconds(300))
                .build();

        when(idempotencyRecordRepository.findByIdempotencyKeyAndExpiresAtAfter(eq("idem_key_001"), any()))
                .thenReturn(Optional.of(cachedRecord));

        ToolExecutionRequest duplicateRequest = new ToolExecutionRequest(
                "req_001", "PaymentService", "payment.refund", "payment", "refund",
                Map.of("amount", 500.0), Instant.now(), "idem_key_001", "corr_001");

        ToolExecutionResponse response = toolGatewayService.executeTool(duplicateRequest, "tsk_3003", agentAuth);

        assertEquals("SUCCESS", response.status());
        assertEquals("exec_cached", response.executionId());
        assertEquals("rfnd_cached", response.downstreamPayload().get("refundId"));

        // Authorization engine MUST NOT be called again on cached replay!
        verify(authorizationEngineService, never()).authorize(any());
    }

    @Test
    void test3_UngrantedToolExecutionBlocked() {
        when(authorizationEngineService.authorize(any())).thenReturn(
                AuthorizationResult.deny("Missing capability grant for task.", List.of("No active grant"), 50));

        ToolExecutionRequest request = new ToolExecutionRequest(
                "req_002", "CustomerService", "customer.update", "customer", "update",
                Map.of("name", "Malicious Update"), Instant.now(), "idem_key_002", "corr_002");

        ToolExecutionResponse response = toolGatewayService.executeTool(request, "tsk_3003", agentAuth);

        assertEquals("DENIED", response.status());
        assertEquals("DENY", response.decision());
        assertNull(response.downstreamPayload());
        assertTrue(response.explanation().contains("Missing capability grant"));
    }

    @Test
    void test4_UnregisteredToolReturnsError() {
        when(authorizationEngineService.authorize(any())).thenReturn(
                new AuthorizationResult("ALLOW", List.of(), List.of("cap-1"), List.of(), List.of(), List.of(), false, "Authorized", 100));

        ToolExecutionRequest request = new ToolExecutionRequest(
                "req_003", "NonExistentToolService", "tool.execute", "system", "run",
                Map.of(), Instant.now(), "idem_key_003", "corr_003");

        ToolExecutionResponse response = toolGatewayService.executeTool(request, "tsk_3003", agentAuth);

        assertEquals("ERROR", response.status());
        assertTrue(response.explanation().contains("not found"));
    }
}
