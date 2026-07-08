package edu.ptit.taskmanagement.dto.auth;

public record AuthResponse(
        String accessToken,
        String tokenType,
        long expiresInSeconds
) {
}
