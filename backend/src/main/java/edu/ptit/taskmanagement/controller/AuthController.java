package edu.ptit.taskmanagement.controller;

import edu.ptit.taskmanagement.dto.auth.AuthResponse;
import edu.ptit.taskmanagement.dto.auth.LoginRequest;
import edu.ptit.taskmanagement.dto.auth.RegisterRequest;
import edu.ptit.taskmanagement.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest request
    ) {
        AuthService.LoginResult result = authService.register(request);
        // Đăng ký xong cho user dùng app ngay: body có access token, cookie giữ refresh token.
        return ResponseEntity.status(201)
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookie(result).toString())
                .body(result.response());
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest request
    ) {
        AuthService.LoginResult result = authService.login(request);
        // Login cũng trả access token ở body và cất refresh token vào cookie.
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookie(result).toString())
                .body(result.response());
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @CookieValue(name = "refreshToken", required = false) String refreshToken
    ) {
        // Browser tự gửi refreshToken cookie; ở đây chỉ cần rotate và trả access token mới.
        AuthService.LoginResult result = authService.refresh(requireRefreshToken(refreshToken));
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, refreshTokenCookie(result).toString())
                .body(result.response());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = "refreshToken", required = false) String refreshToken
    ) {
        // Logout thì revoke token hiện tại và clear cookie phía browser.
        authService.logout(requireRefreshToken(refreshToken));
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, clearRefreshTokenCookie().toString())
                .build();
    }

    private ResponseCookie refreshTokenCookie(AuthService.LoginResult result) {
        // Giới hạn Path để refresh token chỉ đi kèm nhóm API auth.
        return ResponseCookie.from("refreshToken", result.refreshToken())
                .httpOnly(true)
                .path("/api/v1/auth")
                .maxAge(result.refreshTokenMaxAgeSeconds())
                .sameSite("Lax")
                .build();
    }

    private ResponseCookie clearRefreshTokenCookie() {
        return ResponseCookie.from("refreshToken", "")
                .httpOnly(true)
                .path("/api/v1/auth")
                .maxAge(0)
                .sameSite("Lax")
                .build();
    }

    private String requireRefreshToken(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Refresh token cookie is missing"
            );
        }
        return refreshToken;
    }
}
