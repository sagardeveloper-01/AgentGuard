package com.agentguard.policy.service;

import com.agentguard.policy.domain.CapabilityGrantEntity;
import com.agentguard.policy.repository.CapabilityGrantRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

@Service
public class CapabilityScopeServiceImpl implements CapabilityScopeService {

    private static final Logger log = LoggerFactory.getLogger(CapabilityScopeServiceImpl.class);

    private final CapabilityGrantRepository capabilityGrantRepository;
    private final ObjectMapper objectMapper;

    public CapabilityScopeServiceImpl(CapabilityGrantRepository capabilityGrantRepository, ObjectMapper objectMapper) {
        this.capabilityGrantRepository = capabilityGrantRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional
    public CapabilityResult validateAndConsumeCapability(String agentId, String taskId, String toolName) {
        Instant now = Instant.now();
        Optional<CapabilityGrantEntity> grantOpt = capabilityGrantRepository
                .findByAgentIdAndTaskIdAndStatus(agentId, taskId, "ACTIVE");

        if (grantOpt.isEmpty()) {
            log.warn("No active capability grant found for agent: {}, task: {}", agentId, taskId);
            return CapabilityResult.denied("No active capability grant found for task execution context.");
        }

        CapabilityGrantEntity grant = grantOpt.get();

        if (grant.getExpiresAt().isBefore(now)) {
            grant.setStatus("EXPIRED");
            capabilityGrantRepository.save(grant);
            log.warn("Capability grant expired for agent: {}, task: {}", agentId, taskId);
            return CapabilityResult.denied("Capability scope grant has expired.");
        }

        if (grant.getCurrentInvocations() >= grant.getMaxInvocations()) {
            log.warn("Max tool invocations exceeded ({}/{}) for task: {}",
                    grant.getCurrentInvocations(), grant.getMaxInvocations(), taskId);
            return CapabilityResult.denied("Maximum allowed tool invocations exceeded for this task scope.");
        }

        List<String> allowedTools = parseAllowedTools(grant.getAllowedTools());
        if (!allowedTools.contains(toolName) && !allowedTools.contains("*")) {
            log.warn("Tool '{}' not in allowed capability scope for task: {}. Allowed: {}",
                    toolName, taskId, allowedTools);
            return CapabilityResult.denied("Tool '" + toolName + "' is not granted in the active capability scope.");
        }

        grant.setCurrentInvocations(grant.getCurrentInvocations() + 1);
        capabilityGrantRepository.save(grant);

        int remaining = grant.getMaxInvocations() - grant.getCurrentInvocations();
        return CapabilityResult.granted(remaining);
    }

    private List<String> parseAllowedTools(String json) {
        if (json == null || json.isBlank()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.error("Failed to parse allowed_tools JSON payload: {}", json, e);
            return Collections.emptyList();
        }
    }
}
