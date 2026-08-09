package com.agentguard.capabilities.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateCapabilityCatalogRequest(
        @NotBlank String capabilityName,
        @NotBlank String resourceType,
        @NotBlank String action,
        String sensitivity,
        String riskCategory,
        Boolean requiresApproval,
        Double maxTransactionValue,
        String description
) {}
