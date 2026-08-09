package com.agentguard.toolgateway.service;

import com.agentguard.audit.service.AuditLedgerService;
import com.agentguard.authorization.dto.AuthorizationContext;
import com.agentguard.authorization.dto.AuthorizationResult;
import com.agentguard.authorization.service.AuthorizationEngineService;
import com.agentguard.security.principal.AgentPrincipal;
import com.agentguard.toolgateway.adapters.DownstreamToolAdapter;
import com.agentguard.toolgateway.adapters.ToolAdapterRegistry;
import com.agentguard.toolgateway.dto.ToolAdapterResponse;
import com.agentguard.toolgateway.dto.ToolExecutionRequest;
import com.agentguard.toolgateway.dto.ToolExecutionResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class ToolGatewayService {

    private static final Logger log = LoggerFactory.getLogger(ToolGatewayService.class);

    private final IdempotencyEngineService idempotencyEngineService;
    private final AuthorizationEngineService authorizationEngineService;
    private final ToolAdapterRegistry toolAdapterRegistry;
    private final AuditLedgerService auditLedgerService;

    public ToolGatewayService(IdempotencyEngineService idempotencyEngineService,
                              AuthorizationEngineService authorizationEngineService,
                              ToolAdapterRegistry toolAdapterRegistry,
                              AuditLedgerService auditLedgerService) {
        this.idempotencyEngineService = idempotencyEngineService;
        this.authorizationEngineService = authorizationEngineService;
        this.toolAdapterRegistry = toolAdapterRegistry;
        this.auditLedgerService = auditLedgerService;
    }

    public ToolExecutionResponse executeTool(ToolExecutionRequest request, String taskIdFromClient, Authentication authentication) {
        long startTime = System.nanoTime();

        // 1. Server-Side Security Context Derivation (NEVER trust client body for agentId or userId!)
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Unauthenticated request to tool gateway.");
        }

        String derivedAgentId;
        String derivedUserId;

        Object principal = authentication.getPrincipal();
        if (principal instanceof AgentPrincipal agentPrincipal) {
            derivedAgentId = agentPrincipal.getAgentId();
            derivedUserId = agentPrincipal.getOwnerUserId();
        } else {
            // SECURITY: Human user tokens must NOT invoke the tool gateway directly.
            // The gateway enforces agent-principal-only access to prevent privilege escalation
            // where a human session token bypasses agent capability scoping.
            throw new AccessDeniedException(
                    "Tool gateway requires an authenticated agent principal. " +
                    "Human user tokens cannot invoke tool execution directly. " +
                    "Use the agent management API to delegate tasks.");
        }

        if (taskIdFromClient == null || taskIdFromClient.isBlank()) {
            throw new IllegalArgumentException("Task ID is required to invoke the tool gateway. " +
                    "Every tool call must be associated with a valid task context.");
        }
        String taskId = taskIdFromClient;

        log.info("Tool Gateway proxy intercepting request {} for tool '{}' (derived agentId: {}, derived userId: {})",
                request.requestId(), request.toolId(), derivedAgentId, derivedUserId);

        // 2. Idempotency Check (Redis / Postgres Cache Lookup)
        Optional<ToolExecutionResponse> cachedOpt = idempotencyEngineService.findCachedResponse(request.idempotencyKey());
        if (cachedOpt.isPresent()) {
            log.info("Returning cached idempotency response for key '{}'", request.idempotencyKey());
            return cachedOpt.get();
        }

        // 3. Dynamic Capability & Policy Evaluation
        AuthorizationContext authContext = new AuthorizationContext(
                derivedAgentId, derivedUserId, taskId,
                request.capability(), request.resource(), request.action(),
                request.parameters(), request.timestamp() != null ? request.timestamp() : Instant.now(),
                null);

        AuthorizationResult authResult = authorizationEngineService.authorize(authContext);

        if ("DENY".equalsIgnoreCase(authResult.decision())) {
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            ToolExecutionResponse response = ToolExecutionResponse.denied(request.requestId(), authResult.explanation(), durationMicros);
            idempotencyEngineService.recordExecution(request.idempotencyKey(), request.requestId(), derivedAgentId, derivedUserId, taskId, request.toolId(), response, 300);
            return response;
        }

        if ("REQUIRE_APPROVAL".equalsIgnoreCase(authResult.decision())) {
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            ToolExecutionResponse response = new ToolExecutionResponse(
                    request.requestId(), null, "REQUIRE_APPROVAL", "REQUIRE_APPROVAL",
                    null, authResult.explanation(), durationMicros);
            idempotencyEngineService.recordExecution(request.idempotencyKey(), request.requestId(), derivedAgentId, derivedUserId, taskId, request.toolId(), response, 300);
            return response;
        }

        // 4. Downstream Tool Adapter Lookup
        Optional<DownstreamToolAdapter> adapterOpt = toolAdapterRegistry.getAdapter(request.toolId());
        if (adapterOpt.isEmpty()) {
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            ToolExecutionResponse response = ToolExecutionResponse.error(request.requestId(), "Downstream tool adapter '" + request.toolId() + "' not found.", durationMicros);
            return response;
        }

        DownstreamToolAdapter adapter = adapterOpt.get();

        // 5. Downstream Tool Execution with Error/Timeout Handling
        try {
            ToolAdapterResponse adapterResponse = adapter.execute(request);
            long durationMicros = (System.nanoTime() - startTime) / 1000;

            if (adapterResponse.success()) {
                String executionId = "exec_" + UUID.randomUUID().toString().substring(0, 8);
                ToolExecutionResponse response = new ToolExecutionResponse(
                        request.requestId(), executionId, "SUCCESS", "ALLOW",
                        adapterResponse.data(), "Tool executed successfully via AgentGuard gateway proxy.", durationMicros);

                // Cache Idempotency Result
                idempotencyEngineService.recordExecution(request.idempotencyKey(), request.requestId(), derivedAgentId, derivedUserId, taskId, request.toolId(), response, 300);

                // Record Cryptographic SHA-256 Audit Event
                auditLedgerService.recordAuditEntry(
                        derivedAgentId, derivedUserId, taskId,
                        request.capability(), request.action(), "SUCCESS", 0.0,
                        Map.of("executionId", executionId, "toolId", request.toolId()));

                return response;
            } else {
                ToolExecutionResponse response = ToolExecutionResponse.error(request.requestId(), "Downstream tool returned error (" + adapterResponse.httpStatusCode() + "): " + adapterResponse.errorMessage(), durationMicros);
                return response;
            }
        } catch (Exception e) {
            log.error("Failed to execute downstream tool adapter '{}'", request.toolId(), e);
            long durationMicros = (System.nanoTime() - startTime) / 1000;
            return ToolExecutionResponse.error(request.requestId(), "Downstream service error or timeout: " + e.getMessage(), durationMicros);
        }
    }
}
