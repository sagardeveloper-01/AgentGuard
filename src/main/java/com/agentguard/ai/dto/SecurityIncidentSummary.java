package com.agentguard.ai.dto;

import java.util.List;

public record SecurityIncidentSummary(
        String incidentId,
        String timestamp,
        List<String> impactedResources,
        String incidentType,
        String summary,
        String recommendedRemediation
) {}
