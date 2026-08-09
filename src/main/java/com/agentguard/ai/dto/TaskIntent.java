package com.agentguard.ai.dto;

import java.util.List;
import java.util.Map;

public record TaskIntent(
        String taskType,
        List<String> requestedCapabilities,
        List<String> targetResources,
        Map<String, Object> constraints
) {}
