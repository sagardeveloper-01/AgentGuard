package com.agentguard.identity.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateAgentRequest(
        @NotBlank String name,
        @NotBlank String agentType,
        @NotBlank String version
) {}
