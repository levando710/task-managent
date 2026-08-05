package edu.ptit.taskmanagement.auth;

import edu.ptit.taskmanagement.auth.api.dto.LoginRequest;
import edu.ptit.taskmanagement.auth.api.dto.RegisterRequest;
import edu.ptit.taskmanagement.auth.application.service.AuthService;
import edu.ptit.taskmanagement.common.exception.ConflictException;
import edu.ptit.taskmanagement.user.domain.entity.User;
import edu.ptit.taskmanagement.user.infrastructure.repository.UserRepository;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class AuthServiceIntegrationTests {
    @Autowired
    private AuthService authService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private Validator validator;

    @Test
    void emailIsTrimmedValidatedAndStoredInLowercase() {
        RegisterRequest request = new RegisterRequest("  Mixed.Case@Example.COM  ", "password123");

        assertThat(validator.validate(request)).isEmpty();
        authService.register(request);

        User storedUser = userRepository.findByEmail("mixed.case@example.com").orElseThrow();
        assertThat(storedUser.getEmail()).isEqualTo("mixed.case@example.com");
        assertThat(authService.login(new LoginRequest(" MIXED.CASE@EXAMPLE.COM ", "password123")).response())
                .isNotNull();
        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("Mixed.Case@example.com", "password123")
        )).isInstanceOf(ConflictException.class)
                .hasMessageContaining("already registered");
    }
}
