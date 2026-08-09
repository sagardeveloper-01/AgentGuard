package com.agentguard.ai.dto;

import java.util.List;

public record CapabilityRecommendation(
        List<String> recommendedCapabilities,
        double confidenceScore,
        String rationale
) {}
