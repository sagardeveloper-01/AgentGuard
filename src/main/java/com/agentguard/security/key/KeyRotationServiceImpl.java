package com.agentguard.security.key;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

@Service
public class KeyRotationServiceImpl implements KeyRotationService {

    private static final Logger log = LoggerFactory.getLogger(KeyRotationServiceImpl.class);

    private final String activeKeyId;
    private final Map<String, byte[]> keys = new HashMap<>();

    public KeyRotationServiceImpl(
            @Value("${agentguard.security.jwt.active-key-id:v1}") String activeKeyId,
            @Value("${agentguard.security.jwt.secret:agentguard_default_secret_key_minimum_32_bytes_long}") String activeSecret,
            @Value("${agentguard.security.jwt.legacy-key-id:}") String legacyKeyId,
            @Value("${agentguard.security.jwt.legacy-secret:}") String legacySecret) {
        this.activeKeyId = activeKeyId;
        this.keys.put(activeKeyId, activeSecret.getBytes(StandardCharsets.UTF_8));
        // Legacy key support for key rotation: only registered when explicitly configured via environment variable.
        // SECURITY: Never embed a legacy signing secret directly in source code.
        if (StringUtils.hasText(legacyKeyId) && StringUtils.hasText(legacySecret)) {
            this.keys.put(legacyKeyId, legacySecret.getBytes(StandardCharsets.UTF_8));
            log.info("KeyRotationService: Legacy key ID '{}' registered for token validation during rotation window.", legacyKeyId);
        }
    }

    @Override
    public String getActiveKeyId() {
        return activeKeyId;
    }

    @Override
    public byte[] getSigningKey(String keyId) {
        if (keyId == null) {
            return keys.get(activeKeyId);
        }
        byte[] key = keys.get(keyId);
        return key != null ? key : keys.get(activeKeyId);
    }

    @Override
    public Map<String, byte[]> getAllValidKeys() {
        return Collections.unmodifiableMap(keys);
    }
}
