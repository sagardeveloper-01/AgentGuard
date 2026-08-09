package com.agentguard.ai.provider;

public interface LlmProviderAdapter {
    String getProviderName();
    String getModelName();
    String generateText(String prompt);
    boolean isAvailable();
}
