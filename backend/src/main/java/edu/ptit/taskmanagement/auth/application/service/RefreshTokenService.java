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

        if (currentToken.getRevokedAt() != null) {
            revokeAllForUser(user, "REUSED_REFRESH_TOKEN");
            throw new UnauthorizedException("REFRESH_TOKEN_REUSED", "Refresh token reuse detected");
        }

        if (currentToken.getExpiresAt().isBefore(Instant.now())) {
            currentToken.revoke("EXPIRED");
            throw new UnauthorizedException("REFRESH_TOKEN_EXPIRED", "Refresh token expired");
        }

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
        if (refreshToken.getRevokedAt() == null) {
            refreshToken.revoke("LOGOUT");
        }
    }

    @Transactional
    public void revokeAllForUser(User user, String reason) {
        refreshTokenRepository.revokeAllActiveByUser(user, Instant.now(), reason);
    }

    private RefreshToken findToken(String rawToken) {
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
        return Math.toIntExact(refreshTokenExpirationDays * 24 * 60 * 60);
    }

    public record RotatedRefreshToken(User user, String rawToken, int maxAgeSeconds) {
    }
}
