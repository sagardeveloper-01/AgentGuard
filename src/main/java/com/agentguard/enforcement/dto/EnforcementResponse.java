package com.agentguard.enforcement.dto;

import java.util.List;
import java.util.Map;

public record EnforcementResponse(
        String decision, // ALLOW, DENY, REQUIRE_HUMAN_APPROVAL
        double compositeRiskScore,
        String explanation,
        String approvalRequestId,
        Map<String, Object> evaluationDetails,
        long durationMicros
) {
    public static EnforcementResponse deny(String reason, Map<String, Object> details, long micros) {
        return new EnforcementResponse("DENY", 1.0, reason, null, details, micros);
    }
}
