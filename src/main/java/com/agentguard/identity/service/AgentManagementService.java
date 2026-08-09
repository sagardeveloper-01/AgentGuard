package com.agentguard.identity.service;

import com.agentguard.audit.service.AuditLedgerService;
import com.agentguard.identity.domain.AgentEntity;
import com.agentguard.identity.dto.AgentResponse;
import com.agentguard.identity.dto.CreateAgentRequest;
import com.agentguard.identity.repository.AgentRepository;
import com.agentguard.security.evaluator.AgentOwnershipEvaluator;
import com.agentguard.security.principal.UserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class AgentManagementService {

    private static final Logger log = LoggerFactory.getLogger(AgentManagementService.class);

    private final AgentRepository agentRepository;
    private final AgentOwnershipEvaluator agentOwnershipEvaluator;
    private final AuditLedgerService auditLedgerService;

    public AgentManagementService(AgentRepository agentRepository,
                                  AgentOwnershipEvaluator agentOwnershipEvaluator,
                                  AuditLedgerService auditLedgerService) {
        this.agentRepository = agentRepository;
        this.agentOwnershipEvaluator = agentOwnershipEvaluator;
        this.auditLedgerService = auditLedgerService;
    }

    @Transactional
    public AgentResponse registerAgent(CreateAgentRequest request, UserPrincipal currentUser) {
        String agentId = "agt_" + UUID.randomUUID().toString().replace("-", "");

        AgentEntity agent = AgentEntity.builder()
                .agentId(agentId)
                .ownerUserId(currentUser.getUserId())
                .name(request.name())
                .agentType(request.agentType())
                .version(request.version())
                .status("ACTIVE")
                .build();

        AgentEntity saved = agentRepository.save(agent);
        log.info("Registered agent {} owned by user {}", agentId, currentUser.getUserId());

        auditLedgerService.recordAuditEntry(
                agentId, currentUser.getUserId(), "agent_mgmt",
                "AGENT_REGISTERED", "CREATE", "ALLOW", 0.0, Map.of("agentName", request.name()));

        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public AgentResponse getAgentById(String agentId, Authentication authentication) {
        AgentEntity agent = agentOwnershipEvaluator.validateAndGetAgent(agentId, authentication);
        return mapToResponse(agent);
    }

    @Transactional(readOnly = true)
    public List<AgentResponse> listAgentsForOwner(UserPrincipal currentUser) {
        List<AgentEntity> agents = agentRepository.findByOwnerUserId(currentUser.getUserId());
        return agents.stream().map(this::mapToResponse).toList();
    }

    @Transactional
    public AgentResponse suspendAgent(String agentId, Authentication authentication) {
        AgentEntity agent = agentOwnershipEvaluator.validateAndGetAgent(agentId, authentication);
        agent.setStatus("SUSPENDED");
        AgentEntity updated = agentRepository.save(agent);
        log.info("Suspended agent {} by user {}", agentId, authentication.getName());

        auditLedgerService.recordAuditEntry(
                agentId, agent.getOwnerUserId(), "agent_mgmt",
                "AGENT_SUSPENDED", "UPDATE_STATUS", "ALLOW", 0.1, Map.of("newStatus", "SUSPENDED"));

        return mapToResponse(updated);
    }

    @Transactional
    public AgentResponse revokeAgent(String agentId, Authentication authentication) {
        AgentEntity agent = agentOwnershipEvaluator.validateAndGetAgent(agentId, authentication);
        agent.setStatus("REVOKED");
        AgentEntity updated = agentRepository.save(agent);
        log.info("Revoked agent {} by user {}", agentId, authentication.getName());

        auditLedgerService.recordAuditEntry(
                agentId, agent.getOwnerUserId(), "agent_mgmt",
                "AGENT_REVOKED", "UPDATE_STATUS", "ALLOW", 0.2, Map.of("newStatus", "REVOKED"));

        return mapToResponse(updated);
    }

    private AgentResponse mapToResponse(AgentEntity entity) {
        return new AgentResponse(
                entity.getAgentId(),
                entity.getOwnerUserId(),
                entity.getName(),
                entity.getAgentType(),
                entity.getVersion(),
                entity.getStatus(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }
}
