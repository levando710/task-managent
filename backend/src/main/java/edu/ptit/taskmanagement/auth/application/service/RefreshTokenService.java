package edu.ptit.taskmanagement.auth.application.service;

import edu.ptit.taskmanagement.auth.domain.entity.RefreshToken;
import edu.ptit.taskmanagement.auth.infrastructure.repository.RefreshTokenRepository;
import edu.ptit.taskmanagement.common.exception.UnauthorizedException;
import edu.ptit.taskmanagement.user.domain.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Service
public class RefreshTokenService {
    private static final long HOURS_PER_DAY = 24L;
    private static final long MINUTES_PER_HOUR = 60L;
    private static final long SECONDS_PER_MINUTE = 60L;

    private final RefreshTokenRepository refreshTokenRepository;
    private final long refreshTokenExpirationDays;

    public RefreshTokenService(
            RefreshTokenRepository refreshTokenRepository,
            @Value("${app.security.refresh-token-expiration-days}") long refreshTokenExpirationDays
    ) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.refreshTokenExpirationDays = refreshTokenExpirationDays;
    }

    @Transactional
    public String createFor(User user) {
        // Raw token chỉ trả về cho client qua cookie; database chỉ lưu bản hash để giảm rủi ro lộ token.
        String rawToken = UUID.randomUUID() + "." + UUID.randomUUID();
        RefreshToken refreshToken = new RefreshToken(
                user,
                hash(rawToken),
                Instant.now().plusSeconds(refreshTokenExpirationSeconds())
        );
        refreshTokenRepository.save(refreshToken);
        return rawToken;
    }

    @Transactional(noRollbackFor = UnauthorizedException.class)
    public RotatedRefreshToken rotate(String rawToken) {
        RefreshToken currentToken = findToken(rawToken);
        User user = currentToken.getUser();

        // Token đã bị revoke mà còn xuất hiện lại là dấu hiệu reuse; toàn bộ phiên của user phải bị vô hiệu hóa.
        if (currentToken.getRevokedAt() != null) {
            revokeAllForUser(user, "REUSED_REFRESH_TOKEN");
            throw new UnauthorizedException("REFRESH_TOKEN_REUSED", "Refresh token reuse detected");
        }

        // Refresh token hết hạn thì không cấp lại access token mới; user phải đăng nhập lại.
        if (currentToken.getExpiresAt().isBefore(Instant.now())) {
            currentToken.revoke("EXPIRED");
            throw new UnauthorizedException("REFRESH_TOKEN_EXPIRED", "Refresh token expired");
        }

        // Rotation một lần một token giúp giới hạn blast radius nếu refresh token bị lộ ở phía client.
        String newRawToken = UUID.randomUUID() + "." + UUID.randomUUID();
        RefreshToken newToken = new RefreshToken(
                user,
                hash(newRawToken),
                Instant.now().plusSeconds(refreshTokenExpirationSeconds())
        );
        refreshTokenRepository.save(newToken);

        currentToken.revoke("ROTATED");
        currentToken.replaceWith(newToken);

        return new RotatedRefreshToken(user, newRawToken, refreshTokenMaxAgeSeconds());
    }

    @Transactional
    public void revoke(String rawToken) {
        RefreshToken refreshToken = findToken(rawToken);
        if (refreshToken.getRevokedAt() == null) {
            refreshToken.revoke("LOGOUT");
        }
    }

    @Transactional
    public void revokeAllForUser(User user, String reason) {
        refreshTokenRepository.revokeAllActiveByUser(user, Instant.now(), reason);
    }

    private RefreshToken findToken(String rawToken) {
        // Client gửi raw token, còn DB chỉ tra cứu bằng hash để không phải lưu bí mật dạng plain text.
        return refreshTokenRepository.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new UnauthorizedException("REFRESH_TOKEN_INVALID", "Refresh token is invalid"));
    }

    public String hash(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot hash refresh token", exception);
        }
    }

    public int refreshTokenMaxAgeSeconds() {
        return Math.toIntExact(refreshTokenExpirationSeconds());
    }

    private long refreshTokenExpirationSeconds() {
        return refreshTokenExpirationDays * HOURS_PER_DAY * MINUTES_PER_HOUR * SECONDS_PER_MINUTE;
    }

    public record RotatedRefreshToken(User user, String rawToken, int maxAgeSeconds) {
    }
}
