package com.agentguard.ai.dto;

import java.util.List;

public record PromptScanResult(
        boolean isSuspicious,
        double confidenceScore,
        List<String> detectedPatterns,
        String explanation
) {}
