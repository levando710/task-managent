package edu.ptit.taskmanagement.service;

import edu.ptit.taskmanagement.entity.RefreshToken;
import edu.ptit.taskmanagement.entity.User;
import edu.ptit.taskmanagement.repository.RefreshTokenRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;

@Service
public class RefreshTokenService {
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
        // Raw token chỉ nằm ở cookie; DB chỉ giữ hash.
        String rawToken = UUID.randomUUID() + "." + UUID.randomUUID();
        RefreshToken refreshToken = new RefreshToken(
                user,
                hash(rawToken),
                Instant.now().plusSeconds(refreshTokenExpirationDays * 24 * 60 * 60)
        );
        refreshTokenRepository.save(refreshToken);
        return rawToken;
    }

    @Transactional
    public RotatedRefreshToken rotate(String rawToken) {
        RefreshToken currentToken = findToken(rawToken);
        User user = currentToken.getUser();

        // Token đã chết mà xuất hiện lại thì coi như có rủi ro bị lộ, nên đá hết phiên còn sống.
        if (currentToken.getRevokedAt() != null) {
            revokeAllForUser(user, "REUSED_REFRESH_TOKEN");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token reuse detected");
        }

        // Hết hạn thì không cấp token mới, chỉ đánh dấu để còn nhìn lại lịch sử.
        if (currentToken.getExpiresAt().isBefore(Instant.now())) {
            currentToken.revoke("EXPIRED");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expired");
        }

        // Lưu token mới rồi mới gắn token cũ sang ROTATED để trace được chuỗi rotation.
        String newRawToken = UUID.randomUUID() + "." + UUID.randomUUID();
        RefreshToken newToken = new RefreshToken(
                user,
                hash(newRawToken),
                Instant.now().plusSeconds(refreshTokenExpirationDays * 24 * 60 * 60)
        );
        refreshTokenRepository.save(newToken);

        currentToken.revoke("ROTATED");
        currentToken.setReplacedByToken(newToken);

        return new RotatedRefreshToken(user, newRawToken, refreshTokenMaxAgeSeconds());
    }

    @Transactional
    public void revoke(String rawToken) {
        RefreshToken refreshToken = findToken(rawToken);
        // Logout chỉ revoke refresh token; access token cũ tự hết hạn sau tối đa 15 phút.
        if (refreshToken.getRevokedAt() == null) {
            refreshToken.revoke("LOGOUT");
        }
    }

    @Transactional
    public void revokeAllForUser(User user, String reason) {
        refreshTokenRepository.revokeAllActiveByUser(user, Instant.now(), reason);
    }

    private RefreshToken findToken(String rawToken) {
        // Client gửi raw token, còn DB chỉ có hash nên phải hash trước khi tìm.
        return refreshTokenRepository.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token is invalid"));
    }

    public String hash(String rawToken) {
        try {
            // Token đã random đủ dài, SHA-256 ở đây để không lưu raw token trong DB.
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(hash);
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot hash refresh token", exception);
        }
    }

    public int refreshTokenMaxAgeSeconds() {
        return Math.toIntExact(refreshTokenExpirationDays * 24 * 60 * 60);
    }

    public record RotatedRefreshToken(User user, String rawToken, int maxAgeSeconds) {
    }
}
