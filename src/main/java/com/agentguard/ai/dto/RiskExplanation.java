package com.agentguard.ai.dto;

import java.util.List;

public record RiskExplanation(
        String summary,
        String riskCategory,
        List<String> contributingFactors,
        String humanReadableGuidance
) {}
