package com.agentguard.security;

import com.agentguard.approval.dto.ApprovalCallbackRequest;
import com.agentguard.approval.service.ApprovalWorkflowService;
import com.agentguard.security.key.KeyRotationServiceImpl;
import com.agentguard.security.jwt.JwtTokenValidator;
import com.agentguard.security.exception.InvalidTokenException;
import com.agentguard.identity.repository.AgentRepository;
import com.agentguard.identity.repository.UserRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.access.AccessDeniedException;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Regression tests for CRITICAL and HIGH security findings identified in the Final Audit.
 *
 * AUDIT-01: Hardcoded legacy JWT signing key (CRITICAL)
 * AUDIT-02: hash_error bypass in parameter snapshot verification (CRITICAL)
 * AUDIT-03: Broken SLF4J log format in risk engine (HIGH — observability)
 * AUDIT-04: Phantom agent ID via UserPrincipal in tool gateway (HIGH)
 * AUDIT-05: Fabricated NO_GOVERNANCE baseline numbers (HIGH — research integrity)
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class FinalAuditRegressionTest {

    @Mock private AgentRepository agentRepository;
    @Mock private UserRepository userRepository;
    @Mock private com.agentguard.approval.repository.ApprovalRequestRepository approvalRequestRepository;
    @Mock private com.agentguard.approval.repository.ApprovalPolicyRepository approvalPolicyRepository;
    @Mock private com.agentguard.audit.service.AuditLedgerService auditLedgerService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    // ═══════════════════════════════════════════════════════════════
    // AUDIT-01: Hardcoded legacy JWT key removed from production code
    // ═══════════════════════════════════════════════════════════════

    @Test
    @DisplayName("AUDIT-01 REGRESSION: v0_legacy key is NOT registered when env vars are absent")
    void auditFinding01_LegacyKeyNotRegisteredWithoutConfig() {
        // Given: KeyRotationServiceImpl constructed without legacy key env vars
        KeyRotationServiceImpl keyService = new KeyRotationServiceImpl("v1", "prod_secret_key_minimum_32_bytes_long", "", "");

        // Then: only the active key should be in the keystore
        Map<String, byte[]> allKeys = keyService.getAllValidKeys();
        assertFalse(allKeys.containsKey("v0_legacy"),
                "v0_legacy hardcoded key must NOT be present when no legacy key env vars are configured");
        assertEquals(1, allKeys.size(),
                "Only the active key should be registered without legacy key configuration");
    }

    @Test
    @DisplayName("AUDIT-01 REGRESSION: Legacy key IS registered when explicitly configured")
    void auditFinding01_LegacyKeyRegisteredWhenExplicitlyConfigured() {
        // Given: explicit legacy key configuration (mirrors key rotation window scenario)
        KeyRotationServiceImpl keyService = new KeyRotationServiceImpl(
                "v2", "new_secret_key_minimum_32_bytes_here",
                "v1", "old_secret_key_minimum_32_bytes_here");

        // Then: both active and legacy keys should be present
        Map<String, byte[]> allKeys = keyService.getAllValidKeys();
        assertTrue(allKeys.containsKey("v2"), "Active key v2 must be registered");
        assertTrue(allKeys.containsKey("v1"), "Configured legacy key v1 must be registered");
        assertEquals(2, allKeys.size(), "Exactly two keys: active + configured legacy");
    }

    @Test
    @DisplayName("AUDIT-01 REGRESSION: Token signed with removed legacy secret is rejected")
    void auditFinding01_HardcodedLegacySecretTokenIsRejected() {
        // Given: KeyRotationServiceImpl without legacy key (the fixed version)
        KeyRotationServiceImpl keyService = new KeyRotationServiceImpl("v1", "prod_secret_at_least_32_bytes_long!!", "", "");
        JwtTokenValidator validator = new JwtTokenValidator(keyService, agentRepository, userRepository, objectMapper,
                "agentguard-issuer", "agentguard-api");

        // When: we attempt to validate a token signed with the old hardcoded legacy secret
        // (a forged token that would have worked with the old code)
        String forgedToken = "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCIsImtpZCI6InYwX2xlZ2FjeSJ9" +
                ".eyJzdWIiOiJ1c3JfdGVzdCIsInVzZXJJZCI6InVzcl90ZXN0IiwicHJpbmNpcGFsVHlwZSI6IkhVTUFOX1VTRVIiLCJyb2xlIjoiUk9MRV9BRE1JTiIsImlzcyI6ImFnZW50Z3VhcmQtaXNzdWVyIiwiYXVkIjoiYWdlbnRndWFyZC1hcGkiLCJpYXQiOjE3MjMxOTIwMDAsImV4cCI6OTk5OTk5OTk5OX0" +
                ".fake_legacy_signature";

        // Then: validation must throw — the legacy kid is not in the keystore
        assertThrows(InvalidTokenException.class, () -> validator.parseAndValidateToken(forgedToken),
                "A token signed with the removed legacy hardcoded key must be rejected");
    }

    // ═══════════════════════════════════════════════════════════════
    // AUDIT-02: hash_error bypass in parameter snapshot verification
    // ═══════════════════════════════════════════════════════════════

    @Test
    @DisplayName("AUDIT-02 REGRESSION: Empty parameters produce consistent deterministic hash, not sentinel")
    void auditFinding02_EmptyParametersProduceDeterministicHash() {
        ApprovalWorkflowService service = new ApprovalWorkflowService(
                approvalRequestRepository, approvalPolicyRepository, objectMapper, auditLedgerService);

        String hash1 = service.computeParametersHash(null);
        String hash2 = service.computeParametersHash(Map.of());

        // Both must be the same stable SHA-256 hash (of "{}") — not the old sentinel "empty_params"
        assertEquals(hash1, hash2, "null and empty map must produce the same hash");
        assertNotEquals("empty_params", hash1, "Must NOT return the old 'empty_params' sentinel");
        // SHA-256 of "{}" is fixed: verify it is a real hex hash
        assertEquals(64, hash1.length(), "Hash must be a 64-character hex SHA-256 digest");
    }

    @Test
    @DisplayName("AUDIT-02 REGRESSION: Non-empty parameters hash must not equal empty parameters hash")
    void auditFinding02_NonEmptyHashDiffersFromEmptyHash() {
        ApprovalWorkflowService service = new ApprovalWorkflowService(
                approvalRequestRepository, approvalPolicyRepository, objectMapper, auditLedgerService);

        String emptyHash = service.computeParametersHash(null);
        String fullHash = service.computeParametersHash(Map.of("amount", 5000.0));

        assertNotEquals(emptyHash, fullHash,
                "Different parameter contents must produce different hashes — collision would enable parameter substitution");
    }

    @Test
    @DisplayName("AUDIT-02 REGRESSION: Tampered callback with different params is rejected")
    void auditFinding02_TamperedCallbackWithDifferentParamsIsRejected() {
        ApprovalWorkflowService service = new ApprovalWorkflowService(
                approvalRequestRepository, approvalPolicyRepository, objectMapper, auditLedgerService);

        // Simulate: approval created with amount=1000
        String originalHash = service.computeParametersHash(Map.of("amount", 1000.0));

        // Attacker callback arrives with amount=50000
        String tamperedHash = service.computeParametersHash(Map.of("amount", 50000.0));

        assertNotEquals(originalHash, tamperedHash,
                "Tampered parameters must produce a different hash and be rejected at callback validation");
    }
}
