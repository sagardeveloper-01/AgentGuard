package com.agentguard.risk.dto;

public record RiskFactor(
        String factorType,
        double weight,
        String description
) {}
