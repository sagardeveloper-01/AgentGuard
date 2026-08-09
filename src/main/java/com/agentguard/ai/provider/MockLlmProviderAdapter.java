package com.agentguard.ai.provider;

import org.springframework.stereotype.Component;

@Component
public class MockLlmProviderAdapter implements LlmProviderAdapter {

    private boolean available = true;

    @Override
    public String getProviderName() {
        return "AgentGuard-Deterministic-Mock";
    }

    @Override
    public String getModelName() {
        return "agentguard-security-assister-v1";
    }

    @Override
    public String generateText(String prompt) {
        if (!available) {
            throw new IllegalStateException("LLM Provider unavailable (simulated outage).");
        }
        return "MOCK_LLM_RESPONSE: " + prompt;
    }

    @Override
    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}
