package com.agentguard.security.jwt;

import com.agentguard.security.key.KeyRotationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Component
public class JwtTokenProvider {

    private final KeyRotationService keyRotationService;
    private final ObjectMapper objectMapper;
    private final String issuer;
    private final String audience;
    private final long expirationSeconds;

    public JwtTokenProvider(KeyRotationService keyRotationService,
                            ObjectMapper objectMapper,
                            @Value("${agentguard.security.jwt.issuer:agentguard-issuer}") String issuer,
                            @Value("${agentguard.security.jwt.audience:agentguard-api}") String audience,
                            @Value("${agentguard.security.jwt.expiration-seconds:86400}") long expirationSeconds) {
        this.keyRotationService = keyRotationService;
        this.objectMapper = objectMapper;
        this.issuer = issuer;
        this.audience = audience;
        this.expirationSeconds = expirationSeconds;
    }

    public String generateUserToken(String userId, String email, String role) {
        return buildToken(userId, userId, null, email, role, "HUMAN_USER");
    }

    public String generateAgentToken(String agentId, String ownerUserId, String role) {
        return buildToken("agent:" + agentId, ownerUserId, agentId, null, role, "AI_AGENT");
    }

    public String generateCustomToken(String subject, String userId, String agentId, String role, String principalType, String customIssuer, String customAudience, long customExpSeconds) {
        return buildToken(subject, userId, agentId, null, role, principalType, customIssuer, customAudience, customExpSeconds);
    }

    private String buildToken(String subject, String userId, String agentId, String email, String role, String principalType) {
        return buildToken(subject, userId, agentId, email, role, principalType, this.issuer, this.audience, this.expirationSeconds);
    }

    private String buildToken(String subject, String userId, String agentId, String email, String role, String principalType, String tokenIssuer, String tokenAudience, long expSecs) {
        try {
            String activeKeyId = keyRotationService.getActiveKeyId();
            byte[] signingKey = keyRotationService.getSigningKey(activeKeyId);

            Map<String, Object> header = new HashMap<>();
            header.put("alg", "HS256");
            header.put("typ", "JWT");
            header.put("kid", activeKeyId);

            long nowEpoch = Instant.now().getEpochSecond();
            long expEpoch = nowEpoch + expSecs;

            Map<String, Object> claims = new HashMap<>();
            claims.put("sub", subject);
            claims.put("userId", userId);
            if (agentId != null) claims.put("agentId", agentId);
            if (email != null) claims.put("email", email);
            claims.put("role", role);
            claims.put("principalType", principalType);
            claims.put("iss", tokenIssuer);
            claims.put("aud", tokenAudience);
            claims.put("iat", nowEpoch);
            claims.put("exp", expEpoch);

            String headerJson = objectMapper.writeValueAsString(header);
            String claimsJson = objectMapper.writeValueAsString(claims);

            String encodedHeader = Base64.getUrlEncoder().withoutPadding().encodeToString(headerJson.getBytes(StandardCharsets.UTF_8));
            String encodedClaims = Base64.getUrlEncoder().withoutPadding().encodeToString(claimsJson.getBytes(StandardCharsets.UTF_8));

            String dataToSign = encodedHeader + "." + encodedClaims;
            String signature = sign(dataToSign, signingKey);

            return dataToSign + "." + signature;
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate JWT token", e);
        }
    }

    public String sign(String data, byte[] keyBytes) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        SecretKeySpec secretKey = new SecretKeySpec(keyBytes, "HmacSHA256");
        mac.init(secretKey);
        byte[] hash = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
        return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
    }
}
