package com.agentguard.identity.dto;

public record AuthResponse(
        String token,
        String userId,
        String email,
        String role,
        String tokenType
) {
    public static AuthResponse bearer(String token, String userId, String email, String role) {
        return new AuthResponse(token, userId, email, role, "Bearer");
    }
}
