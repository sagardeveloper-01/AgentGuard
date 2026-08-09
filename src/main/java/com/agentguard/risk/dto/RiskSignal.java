package com.agentguard.risk.dto;

public record RiskSignal(
        String signalType,
        String severity, // LOW, MEDIUM, HIGH, CRITICAL
        String evidence,
        double scoreContribution,
        String explanation
) {}
