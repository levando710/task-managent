package edu.ptit.taskmanagement.repository;

import edu.ptit.taskmanagement.entity.RefreshToken;
import edu.ptit.taskmanagement.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    // Dùng khi phát hiện token cũ bị reuse: revoke hết phiên còn sống của user.
    @Modifying
    @Query("""
            update RefreshToken token
            set token.revokedAt = :revokedAt,
                token.revokedReason = :reason
            where token.user = :user
              and token.revokedAt is null
            """)
    int revokeAllActiveByUser(User user, Instant revokedAt, String reason);
}
