package com.agentguard.capabilities.service;

public record ParameterConstraintResult(
        boolean valid,
        String reason
) {
    public static ParameterConstraintResult pass() {
        return new ParameterConstraintResult(true, "All parameter constraints satisfied.");
    }

    public static ParameterConstraintResult fail(String reason) {
        return new ParameterConstraintResult(false, reason);
    }
}
