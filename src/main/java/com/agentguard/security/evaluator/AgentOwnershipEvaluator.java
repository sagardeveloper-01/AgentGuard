package com.agentguard.security.evaluator;

import com.agentguard.identity.domain.AgentEntity;
import com.agentguard.identity.repository.AgentRepository;
import com.agentguard.security.exception.ResourceNotFoundException;
import com.agentguard.security.principal.AgentPrincipal;
import com.agentguard.security.principal.UserPrincipal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

@Component
public class AgentOwnershipEvaluator {

    private static final Logger log = LoggerFactory.getLogger(AgentOwnershipEvaluator.class);
    private static final Pattern VALID_ID_PATTERN = Pattern.compile("^[a-zA-Z0-9_\\-]{3,64}$");

    private final AgentRepository agentRepository;

    public AgentOwnershipEvaluator(AgentRepository agentRepository) {
        this.agentRepository = agentRepository;
    }

    public AgentEntity validateAndGetAgent(String agentId, Authentication authentication) {
        // 1. Validate ID format to prevent path traversal or injection
        if (agentId == null || !VALID_ID_PATTERN.matcher(agentId).matches()) {
            throw new IllegalArgumentException("Invalid identifier format: " + agentId);
        }

        // 2. Fetch Agent Entity
        AgentEntity agent = agentRepository.findById(agentId)
                .orElseThrow(() -> new ResourceNotFoundException("Agent with ID '" + agentId + "' not found."));

        // 3. IDOR Ownership Check
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new AccessDeniedException("Unauthenticated user cannot access agent resources.");
        }

        Object principal = authentication.getPrincipal();

        if (principal instanceof UserPrincipal userPrincipal) {
            boolean isOwner = agent.getOwnerUserId() != null && agent.getOwnerUserId().equals(userPrincipal.getUserId());
            boolean isAdmin = userPrincipal.getAuthorities().stream()
                    .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_SECURITY_OFFICER"));

            if (!isOwner && !isAdmin) {
                log.warn("IDOR Attempt Blocked: User {} tried to access agent {} owned by {}",
                        userPrincipal.getUserId(), agentId, agent.getOwnerUserId());
                throw new AccessDeniedException("IDOR Protection: You do not have ownership rights to access or modify agent '" + agentId + "'.");
            }
        } else if (principal instanceof AgentPrincipal agentPrincipal) {
            if (!agentPrincipal.getAgentId().equals(agentId)) {
                log.warn("IDOR Attempt Blocked: Agent {} tried to impersonate agent {}",
                        agentPrincipal.getAgentId(), agentId);
                throw new AccessDeniedException("IDOR Protection: Agent cannot access or modify another agent's context.");
            }
        } else {
            throw new AccessDeniedException("Unsupported authentication principal type.");
        }

        return agent;
    }
}
