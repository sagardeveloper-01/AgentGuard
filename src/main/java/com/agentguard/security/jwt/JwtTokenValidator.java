package com.agentguard.security.jwt;

import com.agentguard.identity.repository.AgentRepository;
import com.agentguard.identity.repository.UserRepository;
import com.agentguard.security.exception.InvalidTokenException;
import com.agentguard.security.key.KeyRotationService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;

@Component
public class JwtTokenValidator {

    private static final Logger log = LoggerFactory.getLogger(JwtTokenValidator.class);

    private final KeyRotationService keyRotationService;
    private final AgentRepository agentRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;
    private final String expectedIssuer;
    private final String expectedAudience;

    public JwtTokenValidator(KeyRotationService keyRotationService,
                             AgentRepository agentRepository,
                             UserRepository userRepository,
                             ObjectMapper objectMapper,
                             @Value("${agentguard.security.jwt.issuer:agentguard-issuer}") String expectedIssuer,
                             @Value("${agentguard.security.jwt.audience:agentguard-api}") String expectedAudience) {
        this.keyRotationService = keyRotationService;
        this.agentRepository = agentRepository;
        this.userRepository = userRepository;
        this.objectMapper = objectMapper;
        this.expectedIssuer = expectedIssuer;
        this.expectedAudience = expectedAudience;
    }

    public Map<String, Object> parseAndValidateToken(String token) {
        if (token == null || token.isBlank()) {
            throw new InvalidTokenException("JWT bearer token is missing or empty.");
        }

        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new InvalidTokenException("Malformed JWT token structure.");
        }

        try {
            // 1. Parse Header & Claims
            String headerJson = new String(Base64.getUrlDecoder().decode(parts[0]), StandardCharsets.UTF_8);
            String claimsJson = new String(Base64.getUrlDecoder().decode(parts[1]), StandardCharsets.UTF_8);

            Map<String, Object> header = objectMapper.readValue(headerJson, new TypeReference<Map<String, Object>>() {});
            Map<String, Object> claims = objectMapper.readValue(claimsJson, new TypeReference<Map<String, Object>>() {});

            // 2. Validate Signature via KeyRotationService
            String kid = (String) header.get("kid");
            byte[] signingKey = keyRotationService.getSigningKey(kid);

            String expectedSig = calculateHmacSha256(parts[0] + "." + parts[1], signingKey);
            if (!constantTimeEquals(parts[2], expectedSig)) {
                log.warn("JWT token signature validation failed.");
                throw new InvalidTokenException("Invalid JWT signature.");
            }

            // 3. Validate Expiration (exp)
            Object expObj = claims.get("exp");
            if (expObj == null) {
                throw new InvalidTokenException("JWT token is missing expiration claim ('exp').");
            }
            long expEpoch = ((Number) expObj).longValue();
            if (Instant.now().getEpochSecond() >= expEpoch) {
                throw new InvalidTokenException("JWT token has expired.");
            }

            // 4. Validate Issuer (iss)
            String iss = (String) claims.get("iss");
            if (iss == null || !expectedIssuer.equals(iss)) {
                throw new InvalidTokenException("JWT issuer mismatch. Expected: " + expectedIssuer + ", Received: " + iss);
            }

            // 5. Validate Audience (aud)
            String aud = (String) claims.get("aud");
            if (aud == null || !expectedAudience.equals(aud)) {
                throw new InvalidTokenException("JWT audience mismatch. Expected: " + expectedAudience + ", Received: " + aud);
            }

            // 6. Validate Subject State (Agent or User active status)
            String principalType = (String) claims.get("principalType");
            String userId = (String) claims.get("userId");
            String agentId = (String) claims.get("agentId");

            if ("AI_AGENT".equalsIgnoreCase(principalType) && agentId != null) {
                agentRepository.findById(agentId).ifPresent(agent -> {
                    if ("SUSPENDED".equalsIgnoreCase(agent.getStatus())) {
                        throw new InvalidTokenException("Agent " + agentId + " is currently SUSPENDED.");
                    }
                    if ("REVOKED".equalsIgnoreCase(agent.getStatus())) {
                        throw new InvalidTokenException("Agent " + agentId + " is REVOKED.");
                    }
                });
            } else if (userId != null) {
                userRepository.findById(userId).ifPresent(user -> {
                    if ("SUSPENDED".equalsIgnoreCase(user.getStatus()) || "REVOKED".equalsIgnoreCase(user.getStatus())) {
                        throw new InvalidTokenException("User " + userId + " account is inactive or revoked.");
                    }
                });
            }

            return claims;
        } catch (InvalidTokenException e) {
            throw e;
        } catch (Exception e) {
            log.error("Failed to parse/validate JWT token payload", e);
            throw new InvalidTokenException("Invalid or unparseable JWT token payload.");
        }
    }

    private String calculateHmacSha256(String data, byte[] key) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKey = new SecretKeySpec(key, "HmacSHA256");
        mac.init(secretKey);
        byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
    }

    private boolean constantTimeEquals(String a, String b) {
        if (a == null || b == null) return false;
        byte[] aBytes = a.getBytes(StandardCharsets.UTF_8);
        byte[] bBytes = b.getBytes(StandardCharsets.UTF_8);
        if (aBytes.length != bBytes.length) return false;
        int result = 0;
        for (int i = 0; i < aBytes.length; i++) {
            result |= aBytes[i] ^ bBytes[i];
        }
        return result == 0;
    }
}
