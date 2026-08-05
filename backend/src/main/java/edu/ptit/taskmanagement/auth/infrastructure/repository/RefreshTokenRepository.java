package edu.ptit.taskmanagement.auth.infrastructure.repository;

import edu.ptit.taskmanagement.auth.domain.entity.RefreshToken;
import edu.ptit.taskmanagement.user.domain.entity.User;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<RefreshToken> findByTokenHash(String tokenHash);

    List<RefreshToken> findAllByUserIdOrderById(Long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("""
            update RefreshToken token
            set token.revokedAt = :revokedAt,
                token.revokedReason = :reason
            where token.user = :user
              and token.revokedAt is null
            """)
    int revokeAllActiveByUser(User user, Instant revokedAt, String reason);
}
