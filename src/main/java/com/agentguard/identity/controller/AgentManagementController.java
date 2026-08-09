package com.agentguard.identity.controller;

import com.agentguard.identity.dto.AgentResponse;
import com.agentguard.identity.dto.CreateAgentRequest;
import com.agentguard.identity.service.AgentManagementService;
import com.agentguard.security.principal.UserPrincipal;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/agents")
public class AgentManagementController {

    private static final Logger log = LoggerFactory.getLogger(AgentManagementController.class);

    private final AgentManagementService agentManagementService;

    public AgentManagementController(AgentManagementService agentManagementService) {
        this.agentManagementService = agentManagementService;
    }

    @PostMapping
    public ResponseEntity<AgentResponse> registerAgent(@Valid @RequestBody CreateAgentRequest request,
                                                        @AuthenticationPrincipal UserPrincipal currentUser) {
        log.info("Received agent registration request: '{}' for user {}", request.name(), currentUser.getUserId());
        AgentResponse response = agentManagementService.registerAgent(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<AgentResponse>> listMyAgents(@AuthenticationPrincipal UserPrincipal currentUser) {
        log.info("Listing registered agents for user {}", currentUser.getUserId());
        List<AgentResponse> responses = agentManagementService.listAgentsForOwner(currentUser);
        return ResponseEntity.ok(responses);
    }

    @GetMapping("/{agentId}")
    public ResponseEntity<AgentResponse> getAgent(@PathVariable String agentId, Authentication authentication) {
        log.info("Fetching agent details for ID: {}", agentId);
        AgentResponse response = agentManagementService.getAgentById(agentId, authentication);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{agentId}/suspend")
    public ResponseEntity<AgentResponse> suspendAgent(@PathVariable String agentId, Authentication authentication) {
        log.info("Requesting suspension for agent ID: {}", agentId);
        AgentResponse response = agentManagementService.suspendAgent(agentId, authentication);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{agentId}/revoke")
    public ResponseEntity<AgentResponse> revokeAgent(@PathVariable String agentId, Authentication authentication) {
        log.info("Requesting revocation for agent ID: {}", agentId);
        AgentResponse response = agentManagementService.revokeAgent(agentId, authentication);
        return ResponseEntity.ok(response);
    }
}
