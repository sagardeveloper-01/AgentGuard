package com.agentguard.policy.service;

public record CapabilityResult(
        boolean allowed,
        String reason,
        Integer remainingInvocations
) {
    public static CapabilityResult granted(int remainingInvocations) {
        return new CapabilityResult(true, "Tool invocation authorized by capability scope grant.", remainingInvocations);
    }

    public static CapabilityResult denied(String reason) {
        return new CapabilityResult(false, reason, 0);
    }
}
