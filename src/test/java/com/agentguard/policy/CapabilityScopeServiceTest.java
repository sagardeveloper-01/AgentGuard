package com.agentguard.policy;

import com.agentguard.policy.domain.CapabilityGrantEntity;
import com.agentguard.policy.repository.CapabilityGrantRepository;
import com.agentguard.policy.service.CapabilityResult;
import com.agentguard.policy.service.CapabilityScopeService;
import com.agentguard.policy.service.CapabilityScopeServiceImpl;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CapabilityScopeServiceTest {

    @Mock
    private CapabilityGrantRepository capabilityGrantRepository;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private CapabilityScopeService capabilityScopeService;
    private CapabilityGrantEntity validGrant;

    @BeforeEach
    void setUp() {
        capabilityScopeService = new CapabilityScopeServiceImpl(capabilityGrantRepository, objectMapper);

        validGrant = CapabilityGrantEntity.builder()
                .grantId("grant-1")
                .agentId("agent-1")
                .taskId("task-1")
                .allowedTools("[\"READ_DB\", \"HTTP_GET\"]")
                .maxInvocations(10)
                .currentInvocations(2)
                .ttlSeconds(3600)
                .expiresAt(Instant.now().plus(1, ChronoUnit.HOURS))
                .status("ACTIVE")
                .build();
    }

    @Test
    void testValidCapabilityScopeGranted() {
        when(capabilityGrantRepository.findByAgentIdAndTaskIdAndStatus("agent-1", "task-1", "ACTIVE"))
                .thenReturn(Optional.of(validGrant));

        CapabilityResult result = capabilityScopeService.validateAndConsumeCapability("agent-1", "task-1", "READ_DB");

        assertTrue(result.allowed());
        assertEquals(7, result.remainingInvocations());
        assertEquals(3, validGrant.getCurrentInvocations());
        verify(capabilityGrantRepository).save(validGrant);
    }

    @Test
    void testUnallowedToolDenied() {
        when(capabilityGrantRepository.findByAgentIdAndTaskIdAndStatus("agent-1", "task-1", "ACTIVE"))
                .thenReturn(Optional.of(validGrant));

        CapabilityResult result = capabilityScopeService.validateAndConsumeCapability("agent-1", "task-1", "DELETE_DB");

        assertFalse(result.allowed());
        assertTrue(result.reason().contains("DELETE_DB"));
    }

    @Test
    void testExpiredGrantDenied() {
        validGrant.setExpiresAt(Instant.now().minus(1, ChronoUnit.MINUTES));
        when(capabilityGrantRepository.findByAgentIdAndTaskIdAndStatus("agent-1", "task-1", "ACTIVE"))
                .thenReturn(Optional.of(validGrant));

        CapabilityResult result = capabilityScopeService.validateAndConsumeCapability("agent-1", "task-1", "READ_DB");

        assertFalse(result.allowed());
        assertTrue(result.reason().contains("expired"));
        assertEquals("EXPIRED", validGrant.getStatus());
        verify(capabilityGrantRepository).save(validGrant);
    }

    @Test
    void testMaxInvocationsExceededDenied() {
        validGrant.setCurrentInvocations(10);
        when(capabilityGrantRepository.findByAgentIdAndTaskIdAndStatus("agent-1", "task-1", "ACTIVE"))
                .thenReturn(Optional.of(validGrant));

        CapabilityResult result = capabilityScopeService.validateAndConsumeCapability("agent-1", "task-1", "READ_DB");

        assertFalse(result.allowed());
        assertTrue(result.reason().contains("Maximum allowed tool invocations exceeded"));
    }
}
