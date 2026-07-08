package edu.ptit.taskmanagement.service;

import edu.ptit.taskmanagement.dto.auth.AuthResponse;
import edu.ptit.taskmanagement.dto.auth.LoginRequest;
import edu.ptit.taskmanagement.dto.auth.RegisterRequest;
import edu.ptit.taskmanagement.entity.User;
import edu.ptit.taskmanagement.repository.UserRepository;
import edu.ptit.taskmanagement.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    // README yêu cầu access token sống 15 phút.
    private static final long ACCESS_TOKEN_EXPIRES_IN_SECONDS = 15 * 60;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
    }

    @Transactional
    public LoginResult register(RegisterRequest request) {
        // Email là định danh đăng nhập nên không cho trùng.
        if (userRepository.existsByEmail(request.email())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        }

        // Không bao giờ lưu password gốc, chỉ lưu BCrypt hash.
        User user = new User(request.email(), passwordEncoder.encode(request.password()));
        userRepository.save(user);

        // Register xong cấp token luôn để khỏi bắt user login lại.
        String accessToken = jwtService.generateAccessToken(user.getId());
        String refreshToken = refreshTokenService.createFor(user);
        AuthResponse response = new AuthResponse(accessToken, "Bearer", ACCESS_TOKEN_EXPIRES_IN_SECONDS);
        return new LoginResult(response, refreshToken, refreshTokenService.refreshTokenMaxAgeSeconds());
    }

    @Transactional
    public LoginResult login(LoginRequest request) {
        // Không nói rõ sai email hay password để tránh lộ email nào đã tồn tại.
        User user = userRepository.findByEmail(request.email())
                .orElseThrow(() -> invalidCredentials());

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }

        // Mỗi lần login tạo refresh token mới và chỉ lưu hash trong DB.
        String accessToken = jwtService.generateAccessToken(user.getId());
        String refreshToken = refreshTokenService.createFor(user);
        AuthResponse response = new AuthResponse(accessToken, "Bearer", ACCESS_TOKEN_EXPIRES_IN_SECONDS);
        return new LoginResult(response, refreshToken, refreshTokenService.refreshTokenMaxAgeSeconds());
    }

    @Transactional
    public LoginResult refresh(String refreshToken) {
        // Refresh token dùng một lần: token cũ chết, token mới được cấp lại qua cookie.
        RefreshTokenService.RotatedRefreshToken rotatedRefreshToken = refreshTokenService.rotate(refreshToken);
        String accessToken = jwtService.generateAccessToken(rotatedRefreshToken.user().getId());
        AuthResponse response = new AuthResponse(accessToken, "Bearer", ACCESS_TOKEN_EXPIRES_IN_SECONDS);
        return new LoginResult(response, rotatedRefreshToken.rawToken(), rotatedRefreshToken.maxAgeSeconds());
    }

    @Transactional
    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }

    private ResponseStatusException invalidCredentials() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Email or password is incorrect");
    }

    public record LoginResult(AuthResponse response, String refreshToken, int refreshTokenMaxAgeSeconds) {
    }
}
