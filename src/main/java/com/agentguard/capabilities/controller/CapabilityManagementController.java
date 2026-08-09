package com.agentguard.capabilities.controller;

import com.agentguard.capabilities.domain.CapabilityCatalogEntity;
import com.agentguard.capabilities.dto.CreateCapabilityCatalogRequest;
import com.agentguard.capabilities.dto.GrantCapabilityRequest;
import com.agentguard.capabilities.dto.GrantCapabilityResponse;
import com.agentguard.capabilities.service.CapabilityManagementService;
import com.agentguard.security.principal.UserPrincipal;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/capabilities")
public class CapabilityManagementController {

    private static final Logger log = LoggerFactory.getLogger(CapabilityManagementController.class);

    private final CapabilityManagementService capabilityManagementService;

    public CapabilityManagementController(CapabilityManagementService capabilityManagementService) {
        this.capabilityManagementService = capabilityManagementService;
    }

    @PostMapping("/catalog")
    public ResponseEntity<CapabilityCatalogEntity> registerCatalogItem(@Valid @RequestBody CreateCapabilityCatalogRequest request) {
        log.info("Received capability catalog registration for: {}", request.capabilityName());
        CapabilityCatalogEntity created = capabilityManagementService.registerCapabilityInCatalog(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PostMapping("/grant")
    public ResponseEntity<GrantCapabilityResponse> grantCapability(@Valid @RequestBody GrantCapabilityRequest request,
                                                                   @AuthenticationPrincipal UserPrincipal currentUser) {
        log.info("Granting capability {} to agent {} for task {}", request.capabilityName(), request.agentId(), request.taskId());
        GrantCapabilityResponse response = capabilityManagementService.grantCapabilityToTask(request, currentUser);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/grant/{grantId}/revoke")
    public ResponseEntity<GrantCapabilityResponse> revokeGrant(@PathVariable String grantId,
                                                               @AuthenticationPrincipal UserPrincipal currentUser) {
        log.info("Revoking capability grant {}", grantId);
        GrantCapabilityResponse response = capabilityManagementService.revokeCapabilityGrant(grantId, currentUser);
        return ResponseEntity.ok(response);
    }
}
