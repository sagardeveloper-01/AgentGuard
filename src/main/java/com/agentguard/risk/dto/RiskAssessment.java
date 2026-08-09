package com.agentguard.risk.dto;

import java.util.List;

public record RiskAssessment(
        String assessmentId,
        double riskScore, // 0.00 to 1.00
        String riskLevel, // LOW, MEDIUM, HIGH, CRITICAL
        String recommendedDecision, // ALLOW, ENHANCED_CHECKS, REQUIRE_APPROVAL, DENY
        List<RiskSignal> riskSignals,
        String explanation,
        long durationMicros
) {}
