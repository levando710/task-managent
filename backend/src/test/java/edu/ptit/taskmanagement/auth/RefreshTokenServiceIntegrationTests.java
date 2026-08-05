package edu.ptit.taskmanagement.auth;

import edu.ptit.taskmanagement.auth.application.service.AuthService;
import edu.ptit.taskmanagement.auth.application.service.RefreshTokenService;
import edu.ptit.taskmanagement.auth.domain.entity.RefreshToken;
import edu.ptit.taskmanagement.auth.infrastructure.repository.RefreshTokenRepository;
import edu.ptit.taskmanagement.common.exception.UnauthorizedException;
import edu.ptit.taskmanagement.user.domain.entity.User;
import edu.ptit.taskmanagement.user.infrastructure.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
class RefreshTokenServiceIntegrationTests {
    @Autowired
    private AuthService authService;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void reusedTokenRevokesEveryActiveSessionAndCommitsTheRevocation() {
        User user = createUser("refresh-reuse@example.com");
        String originalToken = refreshTokenService.createFor(user);
        authService.refresh(originalToken);

        assertThatThrownBy(() -> authService.refresh(originalToken))
                .isInstanceOfSatisfying(UnauthorizedException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("REFRESH_TOKEN_REUSED")
                );

        List<RefreshToken> tokens = refreshTokenRepository.findAllByUserIdOrderById(user.getId());
        assertThat(tokens).hasSize(2).allSatisfy(token -> assertThat(token.getRevokedAt()).isNotNull());
        assertThat(tokens.get(0).getRevokedReason()).isEqualTo("ROTATED");
        assertThat(tokens.get(1).getRevokedReason()).isEqualTo("REUSED_REFRESH_TOKEN");
    }

    @Test
    void expiredTokenRemainsRevokedAfterUnauthorizedResponse() {
        User user = createUser("refresh-expired@example.com");
        String rawToken = "expired-token";
        RefreshToken expiredToken = refreshTokenRepository.save(new RefreshToken(
                user,
                refreshTokenService.hash(rawToken),
                Instant.now().minusSeconds(1)
        ));

        assertThatThrownBy(() -> authService.refresh(rawToken))
                .isInstanceOfSatisfying(UnauthorizedException.class, exception ->
                        assertThat(exception.getCode()).isEqualTo("REFRESH_TOKEN_EXPIRED")
                );

        RefreshToken storedToken = refreshTokenRepository.findById(expiredToken.getId()).orElseThrow();
        assertThat(storedToken.getRevokedReason()).isEqualTo("EXPIRED");
        assertThat(storedToken.getRevokedAt()).isNotNull();
    }

    @Test
    void concurrentRotationAllowsOneWinnerThenRevokesItsReplacement() throws Exception {
        User user = createUser("refresh-concurrent@example.com");
        String rawToken = refreshTokenService.createFor(user);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);

        ExecutorService executor = Executors.newFixedThreadPool(2);
        try {
            Future<String> first = executor.submit(() -> rotateAfterSignal(rawToken, ready, start));
            Future<String> second = executor.submit(() -> rotateAfterSignal(rawToken, ready, start));
            assertThat(ready.await(5, TimeUnit.SECONDS)).isTrue();
            start.countDown();

            assertThat(List.of(first.get(5, TimeUnit.SECONDS), second.get(5, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder("ROTATED", "REFRESH_TOKEN_REUSED");
        } finally {
            executor.shutdownNow();
        }

        assertThat(refreshTokenRepository.findAllByUserIdOrderById(user.getId()))
                .hasSize(2)
                .allSatisfy(token -> assertThat(token.getRevokedAt()).isNotNull());
    }

    private String rotateAfterSignal(String rawToken, CountDownLatch ready, CountDownLatch start) throws Exception {
        ready.countDown();
        start.await();
        try {
            authService.refresh(rawToken);
            return "ROTATED";
        } catch (UnauthorizedException exception) {
            return exception.getCode();
        }
    }

    private User createUser(String email) {
        return userRepository.save(new User(email, passwordEncoder.encode("password123")));
    }
}
