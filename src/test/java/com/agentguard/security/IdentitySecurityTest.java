package com.agentguard.security;

import com.agentguard.audit.service.AuditLedgerService;
import com.agentguard.identity.domain.AgentEntity;
import com.agentguard.identity.domain.UserEntity;
import com.agentguard.identity.repository.AgentRepository;
import com.agentguard.identity.repository.UserRepository;
import com.agentguard.security.evaluator.AgentOwnershipEvaluator;
import com.agentguard.security.exception.InvalidTokenException;
import com.agentguard.security.jwt.JwtTokenProvider;
import com.agentguard.security.jwt.JwtTokenValidator;
import com.agentguard.security.key.KeyRotationServiceImpl;
import com.agentguard.security.principal.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IdentitySecurityTest {

    @Mock private UserRepository userRepository;
    @Mock private AgentRepository agentRepository;
    @Mock private AuditLedgerService auditLedgerService;

    private final ObjectMapper objectMapper = new ObjectMapper();
    private KeyRotationServiceImpl keyRotationService;
    private JwtTokenProvider jwtTokenProvider;
    private JwtTokenValidator jwtTokenValidator;
    private AgentOwnershipEvaluator agentOwnershipEvaluator;

    private static final String DEFAULT_ISSUER = "agentguard-issuer";
    private static final String DEFAULT_AUDIENCE = "agentguard-api";

    @BeforeEach
    void setUp() {
        keyRotationService = new KeyRotationServiceImpl("v1", "test_secret_key_minimum_32_bytes_long_secret", "", "");
        jwtTokenProvider = new JwtTokenProvider(keyRotationService, objectMapper, DEFAULT_ISSUER, DEFAULT_AUDIENCE, 3600);
        jwtTokenValidator = new JwtTokenValidator(keyRotationService, agentRepository, userRepository, objectMapper, DEFAULT_ISSUER, DEFAULT_AUDIENCE);
        agentOwnershipEvaluator = new AgentOwnershipEvaluator(agentRepository);
    }

    @Test
    void testValidAuthenticationUserToken() {
        String token = jwtTokenProvider.generateUserToken("usr_1001", "alice@enterprise.com", "ROLE_USER");
        Map<String, Object> claims = jwtTokenValidator.parseAndValidateToken(token);

        assertEquals("usr_1001", claims.get("userId"));
        assertEquals("alice@enterprise.com", claims.get("email"));
        assertEquals("ROLE_USER", claims.get("role"));
        assertEquals("HUMAN_USER", claims.get("principalType"));
    }

    @Test
    void testValidAuthenticationAgentToken() {
        String token = jwtTokenProvider.generateAgentToken("agt_2002", "usr_1001", "ROLE_AGENT");
        Map<String, Object> claims = jwtTokenValidator.parseAndValidateToken(token);

        assertEquals("agt_2002", claims.get("agentId"));
        assertEquals("usr_1001", claims.get("userId"));
        assertEquals("AI_AGENT", claims.get("principalType"));
    }

    @Test
    void testExpiredTokenRejected() {
        String token = jwtTokenProvider.generateCustomToken("usr_1001", "usr_1001", null, "ROLE_USER", "HUMAN_USER", DEFAULT_ISSUER, DEFAULT_AUDIENCE, -10);

        InvalidTokenException exception = assertThrows(InvalidTokenException.class, () ->
                jwtTokenValidator.parseAndValidateToken(token));

        assertTrue(exception.getMessage().contains("expired"));
    }

    @Test
    void testInvalidSignatureRejected() {
        String token = jwtTokenProvider.generateUserToken("usr_1001", "alice@enterprise.com", "ROLE_USER");
        String tamperedToken = token.substring(0, token.lastIndexOf(".") + 1) + "invalid_signature_bytes";

        InvalidTokenException exception = assertThrows(InvalidTokenException.class, () ->
                jwtTokenValidator.parseAndValidateToken(tamperedToken));

        assertTrue(exception.getMessage().contains("signature"));
    }

    @Test
    void testWrongAudienceRejected() {
        String token = jwtTokenProvider.generateCustomToken("usr_1001", "usr_1001", null, "ROLE_USER", "HUMAN_USER", DEFAULT_ISSUER, "wrong-aud", 3600);

        InvalidTokenException exception = assertThrows(InvalidTokenException.class, () ->
                jwtTokenValidator.parseAndValidateToken(token));

        assertTrue(exception.getMessage().contains("audience mismatch"));
    }

    @Test
    void testWrongIssuerRejected() {
        String token = jwtTokenProvider.generateCustomToken("usr_1001", "usr_1001", null, "ROLE_USER", "HUMAN_USER", "rogue-issuer", DEFAULT_AUDIENCE, 3600);

        InvalidTokenException exception = assertThrows(InvalidTokenException.class, () ->
                jwtTokenValidator.parseAndValidateToken(token));

        assertTrue(exception.getMessage().contains("issuer mismatch"));
    }

    @Test
    void testSuspendedAgentRejected() {
        AgentEntity suspendedAgent = AgentEntity.builder()
                .agentId("agt_suspended")
                .ownerUserId("usr_1001")
                .status("SUSPENDED")
                .build();
        when(agentRepository.findById("agt_suspended")).thenReturn(Optional.of(suspendedAgent));

        String token = jwtTokenProvider.generateAgentToken("agt_suspended", "usr_1001", "ROLE_AGENT");

        InvalidTokenException exception = assertThrows(InvalidTokenException.class, () ->
                jwtTokenValidator.parseAndValidateToken(token));

        assertTrue(exception.getMessage().contains("SUSPENDED"));
    }

    @Test
    void testRevokedAgentRejected() {
        AgentEntity revokedAgent = AgentEntity.builder()
                .agentId("agt_revoked")
                .ownerUserId("usr_1001")
                .status("REVOKED")
                .build();
        when(agentRepository.findById("agt_revoked")).thenReturn(Optional.of(revokedAgent));

        String token = jwtTokenProvider.generateAgentToken("agt_revoked", "usr_1001", "ROLE_AGENT");

        InvalidTokenException exception = assertThrows(InvalidTokenException.class, () ->
                jwtTokenValidator.parseAndValidateToken(token));

        assertTrue(exception.getMessage().contains("REVOKED"));
    }

    @Test
    void testIDORAttemptBlocked() {
        AgentEntity userA_Agent = AgentEntity.builder()
                .agentId("agt_user_a")
                .ownerUserId("usr_user_a")
                .name("User A Agent")
                .status("ACTIVE")
                .build();
        when(agentRepository.findById("agt_user_a")).thenReturn(Optional.of(userA_Agent));

        // User B attempts to access User A's agent
        UserPrincipal userB = new UserPrincipal("usr_user_b", "user_b@enterprise.com", "ROLE_USER");
        Authentication userBAuth = new UsernamePasswordAuthenticationToken(userB, null, userB.getAuthorities());

        AccessDeniedException exception = assertThrows(AccessDeniedException.class, () ->
                agentOwnershipEvaluator.validateAndGetAgent("agt_user_a", userBAuth));

        assertTrue(exception.getMessage().contains("IDOR Protection"));
    }

    @Test
    void testValidAgentOwnershipAllowed() {
        AgentEntity userA_Agent = AgentEntity.builder()
                .agentId("agt_user_a")
                .ownerUserId("usr_user_a")
                .name("User A Agent")
                .status("ACTIVE")
                .build();
        when(agentRepository.findById("agt_user_a")).thenReturn(Optional.of(userA_Agent));

        UserPrincipal userA = new UserPrincipal("usr_user_a", "user_a@enterprise.com", "ROLE_USER");
        Authentication userAAuth = new UsernamePasswordAuthenticationToken(userA, null, userA.getAuthorities());

        AgentEntity result = agentOwnershipEvaluator.validateAndGetAgent("agt_user_a", userAAuth);
        assertNotNull(result);
        assertEquals("agt_user_a", result.getAgentId());
    }

    @Test
    void testAdminPrivilegeBoundaryBypassesIDOR() {
        AgentEntity userA_Agent = AgentEntity.builder()
                .agentId("agt_user_a")
                .ownerUserId("usr_user_a")
                .name("User A Agent")
                .status("ACTIVE")
                .build();
        when(agentRepository.findById("agt_user_a")).thenReturn(Optional.of(userA_Agent));

        // Security Admin can access any agent
        UserPrincipal adminUser = new UserPrincipal("usr_admin", "admin@enterprise.com", "ROLE_ADMIN");
        Authentication adminAuth = new UsernamePasswordAuthenticationToken(adminUser, null, adminUser.getAuthorities());

        AgentEntity result = agentOwnershipEvaluator.validateAndGetAgent("agt_user_a", adminAuth);
        assertNotNull(result);
        assertEquals("agt_user_a", result.getAgentId());
    }

    @Test
    void testInvalidIdentifierFormatRejected() {
        UserPrincipal userA = new UserPrincipal("usr_user_a", "user_a@enterprise.com", "ROLE_USER");
        Authentication userAAuth = new UsernamePasswordAuthenticationToken(userA, null, userA.getAuthorities());

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () ->
                agentOwnershipEvaluator.validateAndGetAgent("../../../etc/passwd", userAAuth));

        assertTrue(exception.getMessage().contains("Invalid identifier format"));
    }
}
