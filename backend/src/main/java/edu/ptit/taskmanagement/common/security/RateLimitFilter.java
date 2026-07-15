package edu.ptit.taskmanagement.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class RateLimitFilter extends OncePerRequestFilter {
    private static final long RATE_LIMIT_WINDOW_SECONDS = 60L;
    private static final int EMPTY_TOKEN_COUNT = 0;

    private final int requestsPerMinute;
    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    public RateLimitFilter(@Value("${app.security.rate-limit.requests-per-minute}") int requestsPerMinute) {
        this.requestsPerMinute = requestsPerMinute;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String key = resolveKey(request);
        Bucket bucket = buckets.computeIfAbsent(key, ignored -> new Bucket(requestsPerMinute, Instant.now().getEpochSecond()));

        if (!bucket.tryConsume(requestsPerMinute)) {
            response.setStatus(429);
            response.setContentType("application/json");
            response.getWriter().write("{\"message\":\"Rate limit exceeded\"}");
            return;
        }

        filterChain.doFilter(request, response);
    }

    private String resolveKey(HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return "user:" + user.id();
        }
        return "ip:" + request.getRemoteAddr();
    }

    private static final class Bucket {
        private int tokens;
        private long windowStartedAt;

        private Bucket(int tokens, long windowStartedAt) {
            this.tokens = tokens;
            this.windowStartedAt = windowStartedAt;
        }

        private synchronized boolean tryConsume(int capacity) {
            long now = Instant.now().getEpochSecond();
            if (now - windowStartedAt >= RATE_LIMIT_WINDOW_SECONDS) {
                tokens = capacity;
                windowStartedAt = now;
            }
            if (tokens <= EMPTY_TOKEN_COUNT) {
                return false;
            }
            tokens--;
            return true;
        }
    }
}
