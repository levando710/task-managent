package edu.ptit.taskmanagement.auth.application.mapper;

import edu.ptit.taskmanagement.auth.api.dto.AuthResponse;
import org.springframework.stereotype.Component;

@Component
public class AuthResponseMapper {
    public AuthResponse toResponse(String accessToken, long expiresInSeconds) {
        return new AuthResponse(accessToken, "Bearer", expiresInSeconds);
    }
}
