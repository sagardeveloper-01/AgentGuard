package com.agentguard.capabilities.service;

import com.agentguard.audit.service.AuditLedgerService;
import com.agentguard.capabilities.domain.CapabilityCatalogEntity;
import com.agentguard.capabilities.domain.DynamicCapabilityGrantEntity;
import com.agentguard.capabilities.dto.CreateCapabilityCatalogRequest;
import com.agentguard.capabilities.dto.GrantCapabilityRequest;
import com.agentguard.capabilities.dto.GrantCapabilityResponse;
import com.agentguard.capabilities.repository.CapabilityCatalogRepository;
import com.agentguard.capabilities.repository.DynamicCapabilityGrantRepository;
import com.agentguard.identity.domain.AgentEntity;
import com.agentguard.identity.repository.AgentRepository;
import com.agentguard.security.exception.ResourceNotFoundException;
import com.agentguard.security.principal.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

import java.util.Map;
import java.util.UUID;

@Service
public class CapabilityManagementService {

    private static final Logger log = LoggerFactory.getLogger(CapabilityManagementService.class);

    private final CapabilityCatalogRepository capabilityCatalogRepository;
    private final DynamicCapabilityGrantRepository dynamicCapabilityGrantRepository;
    private final AgentRepository agentRepository;
    private final ObjectMapper objectMapper;
    private final AuditLedgerService auditLedgerService;

    public CapabilityManagementService(CapabilityCatalogRepository capabilityCatalogRepository,
                                       DynamicCapabilityGrantRepository dynamicCapabilityGrantRepository,
                                       AgentRepository agentRepository,
                                       ObjectMapper objectMapper,
                                       AuditLedgerService auditLedgerService) {
        this.capabilityCatalogRepository = capabilityCatalogRepository;
        this.dynamicCapabilityGrantRepository = dynamicCapabilityGrantRepository;
        this.agentRepository = agentRepository;
        this.objectMapper = objectMapper;
        this.auditLedgerService = auditLedgerService;
    }

    @Transactional
    public CapabilityCatalogEntity registerCapabilityInCatalog(CreateCapabilityCatalogRequest request) {
        CapabilityCatalogEntity capability = CapabilityCatalogEntity.builder()
                .capabilityName(request.capabilityName())
                .resourceType(request.resourceType())
                .action(request.action())
                .sensitivity(request.sensitivity())
                .riskCategory(request.riskCategory())
                .requiresApproval(request.requiresApproval())
                .maxTransactionValue(request.maxTransactionValue())
                .description(request.description())
                .build();

        CapabilityCatalogEntity saved = capabilityCatalogRepository.save(capability);
        log.info("Registered capability catalog entry: {}", saved.getCapabilityName());
        return saved;
    }

    @Transactional
    public GrantCapabilityResponse grantCapabilityToTask(GrantCapabilityRequest request, UserPrincipal currentUser) {
        // 1. Verify Agent Existence & Ownership
        AgentEntity agent = agentRepository.findById(request.agentId())
                .orElseThrow(() -> new ResourceNotFoundException("Agent '" + request.agentId() + "' not found."));

        if (!agent.getOwnerUserId().equals(currentUser.getUserId()) && !currentUser.getRole().equals("ROLE_ADMIN")) {
            throw new AccessDeniedException("IDOR Protection: You do not own agent '" + request.agentId() + "'.");
        }

        // 2. Verify Capability Catalog Existence
        capabilityCatalogRepository.findByCapabilityName(request.capabilityName())
                .orElseThrow(() -> new ResourceNotFoundException("Capability '" + request.capabilityName() + "' is not registered in system catalog."));

        // 3. Serialize Parameter Constraints JSON
        String constraintsJson = null;
        if (request.parameterConstraints() != null && !request.parameterConstraints().isEmpty()) {
            try {
                constraintsJson = objectMapper.writeValueAsString(request.parameterConstraints());
            } catch (Exception e) {
                log.warn("Failed to serialize parameter constraints: {}", e.getMessage());
            }
        }

        int ttlSeconds = request.ttlSeconds() != null ? request.ttlSeconds() : 3600;
        int maxInvocations = request.maxInvocations() != null ? request.maxInvocations() : 100;
        Instant expiresAt = Instant.now().plusSeconds(ttlSeconds);
        String grantId = "cap_" + UUID.randomUUID().toString().replace("-", "");

        DynamicCapabilityGrantEntity grant = DynamicCapabilityGrantEntity.builder()
                .grantId(grantId)
                .agentId(request.agentId())
                .userId(currentUser.getUserId())
                .taskId(request.taskId())
                .capabilityName(request.capabilityName())
                .parameterConstraintsJson(constraintsJson)
                .maxInvocations(maxInvocations)
                .currentInvocations(0)
                .ttlSeconds(ttlSeconds)
                .expiresAt(expiresAt)
                .status("ACTIVE")
                .build();

        DynamicCapabilityGrantEntity saved = dynamicCapabilityGrantRepository.save(grant);
        log.info("Issued dynamic capability grant {} for capability {} on task {}", grantId, request.capabilityName(), request.taskId());

        auditLedgerService.recordAuditEntry(
                request.agentId(), currentUser.getUserId(), request.taskId(),
                request.capabilityName(), "GRANT", "ALLOW", 0.0, Map.of("grantId", grantId));

        return mapToResponse(saved);
    }

    @Transactional
    public GrantCapabilityResponse revokeCapabilityGrant(String grantId, UserPrincipal currentUser) {
        DynamicCapabilityGrantEntity grant = dynamicCapabilityGrantRepository.findById(grantId)
                .orElseThrow(() -> new ResourceNotFoundException("Capability grant '" + grantId + "' not found."));

        if (!grant.getUserId().equals(currentUser.getUserId()) && !currentUser.getRole().equals("ROLE_ADMIN")) {
            throw new AccessDeniedException("IDOR Protection: You do not own capability grant '" + grantId + "'.");
        }

        grant.setStatus("REVOKED");
        DynamicCapabilityGrantEntity updated = dynamicCapabilityGrantRepository.save(grant);
        log.info("Revoked dynamic capability grant {}", grantId);

        auditLedgerService.recordAuditEntry(
                grant.getAgentId(), currentUser.getUserId(), grant.getTaskId(),
                grant.getCapabilityName(), "REVOKE", "ALLOW", 0.1, Map.of("grantId", grantId));

        return mapToResponse(updated);
    }

    private GrantCapabilityResponse mapToResponse(DynamicCapabilityGrantEntity entity) {
        return new GrantCapabilityResponse(
                entity.getGrantId(),
                entity.getAgentId(),
                entity.getUserId(),
                entity.getTaskId(),
                entity.getCapabilityName(),
                entity.getParameterConstraintsJson(),
                entity.getMaxInvocations(),
                entity.getCurrentInvocations(),
                entity.getExpiresAt(),
                entity.getStatus(),
                entity.getCreatedAt()
        );
    }
}
