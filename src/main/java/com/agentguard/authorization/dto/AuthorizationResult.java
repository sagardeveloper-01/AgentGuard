package com.agentguard.authorization.dto;

import java.util.List;

public record AuthorizationResult(
        String decision, // ALLOW, DENY, REQUIRE_APPROVAL
        List<String> matchedPolicies,
        List<String> matchedCapabilities,
        List<String> denials,
        List<String> constraints,
        List<String> riskFactors,
        boolean approvalRequirement,
        String explanation,
        long durationMicros
) {
    public static AuthorizationResult deny(String explanation, List<String> denials, long micros) {
        return new AuthorizationResult("DENY", List.of(), List.of(), denials, List.of(), List.of(), false, explanation, micros);
    }
}
