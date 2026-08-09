package com.agentguard.security.key;

import java.util.Map;

public interface KeyRotationService {
    String getActiveKeyId();
    byte[] getSigningKey(String keyId);
    Map<String, byte[]> getAllValidKeys();
}
