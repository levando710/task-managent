package edu.ptit.taskmanagement.auth.application.service;

import edu.ptit.taskmanagement.auth.api.dto.AuthResponse;
import edu.ptit.taskmanagement.auth.api.dto.LoginRequest;
import edu.ptit.taskmanagement.auth.api.dto.RegisterRequest;
import edu.ptit.taskmanagement.auth.application.mapper.AuthResponseMapper;
import edu.ptit.taskmanagement.common.exception.ConflictException;
import edu.ptit.taskmanagement.common.exception.ServiceUnavailableException;
import edu.ptit.taskmanagement.common.exception.UnauthorizedException;
import edu.ptit.taskmanagement.common.normalization.EmailNormalizer;
import edu.ptit.taskmanagement.common.security.JwtService;
import edu.ptit.taskmanagement.user.domain.entity.User;
import edu.ptit.taskmanagement.user.infrastructure.repository.UserRepository;
import org.springframework.dao.DataAccessException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private static final long ACCESS_TOKEN_EXPIRATION_MINUTES = 15L;
    private static final long SECONDS_PER_MINUTE = 60L;
    private static final long ACCESS_TOKEN_EXPIRES_IN_SECONDS =
            ACCESS_TOKEN_EXPIRATION_MINUTES * SECONDS_PER_MINUTE;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenService refreshTokenService;
    private final AuthResponseMapper authResponseMapper;

    public AuthService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RefreshTokenService refreshTokenService,
            AuthResponseMapper authResponseMapper
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenService = refreshTokenService;
        this.authResponseMapper = authResponseMapper;
    }

    @Transactional
    public LoginResult register(RegisterRequest request) {
        String normalizedEmail = EmailNormalizer.normalize(request.email());
        // Kiểm tra sớm để trả lỗi nghiệp vụ rõ ràng trước khi đụng vào unique constraint của DB.
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ConflictException("EMAIL_ALREADY_REGISTERED", "Email is already registered");
        }

        User user = new User(normalizedEmail, passwordEncoder.encode(request.password()));
        persistUser(user);

        String accessToken = jwtService.generateAccessToken(user.getId());
        String refreshToken = refreshTokenService.createFor(user);
        AuthResponse response = authResponseMapper.toResponse(accessToken, ACCESS_TOKEN_EXPIRES_IN_SECONDS);
        return new LoginResult(response, refreshToken, refreshTokenService.refreshTokenMaxAgeSeconds());
    }

    @Transactional
    public LoginResult login(LoginRequest request) {
        User user = userRepository.findByEmail(EmailNormalizer.normalize(request.email()))
                .orElseThrow(this::invalidCredentials);

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials();
        }

        String accessToken = jwtService.generateAccessToken(user.getId());
        String refreshToken = refreshTokenService.createFor(user);
        AuthResponse response = authResponseMapper.toResponse(accessToken, ACCESS_TOKEN_EXPIRES_IN_SECONDS);
        return new LoginResult(response, refreshToken, refreshTokenService.refreshTokenMaxAgeSeconds());
    }

    public LoginResult refresh(String refreshToken) {
        RefreshTokenService.RotatedRefreshToken rotatedRefreshToken = refreshTokenService.rotate(refreshToken);
        String accessToken = jwtService.generateAccessToken(rotatedRefreshToken.user().getId());
        AuthResponse response = authResponseMapper.toResponse(accessToken, ACCESS_TOKEN_EXPIRES_IN_SECONDS);
        return new LoginResult(response, rotatedRefreshToken.rawToken(), rotatedRefreshToken.maxAgeSeconds());
    }

    public void logout(String refreshToken) {
        refreshTokenService.revoke(refreshToken);
    }

    private UnauthorizedException invalidCredentials() {
        return new UnauthorizedException("INVALID_CREDENTIALS", "Email or password is incorrect");
    }

    private void persistUser(User user) {
        try {
            // Dùng saveAndFlush để unique constraint nổ ngay trong transaction hiện tại;
            // nhờ đó race condition khi hai request đăng ký cùng email vẫn được map về 409 có kiểm soát.
            userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("EMAIL_ALREADY_REGISTERED", "Email is already registered");
        } catch (DataAccessException exception) {
            throw new ServiceUnavailableException("DATABASE_UNAVAILABLE", "Database is temporarily unavailable");
        }
    }

    public record LoginResult(AuthResponse response, String refreshToken, int refreshTokenMaxAgeSeconds) {
    }
}
