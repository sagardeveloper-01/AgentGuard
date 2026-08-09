package com.agentguard.policy.service;

public interface CapabilityScopeService {
    CapabilityResult validateAndConsumeCapability(String agentId, String taskId, String toolName);
}
