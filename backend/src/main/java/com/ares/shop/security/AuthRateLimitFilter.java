package com.ares.shop.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Giới hạn tần suất theo IP (sliding 60s window) cho các API xác thực nhạy cảm nhằm chống brute-force / spam OTP.
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class AuthRateLimitFilter extends OncePerRequestFilter {
    private static final long WINDOW_MS = 60_000L;
    private static final int MAX_BUCKETS = 10_000;

    private final ConcurrentHashMap<String, Deque<Long>> buckets = new ConcurrentHashMap<>();
    private final ObjectMapper json = new ObjectMapper();
    private final boolean enabled;
    private final int loginLimit;
    private final int registerLimit;
    private final int forgotLimit;

    public AuthRateLimitFilter(
            @Value("${app.security.rate-limit.enabled:true}") boolean enabled,
            @Value("${app.security.rate-limit.login-per-minute:30}") int loginLimit,
            @Value("${app.security.rate-limit.register-per-minute:15}") int registerLimit,
            @Value("${app.security.rate-limit.forgot-per-minute:10}") int forgotLimit) {
        this.enabled = enabled;
        this.loginLimit = Math.max(1, loginLimit);
        this.registerLimit = Math.max(1, registerLimit);
        this.forgotLimit = Math.max(1, forgotLimit);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        if (!enabled || !"POST".equalsIgnoreCase(req.getMethod())) {
            chain.doFilter(req, res);
            return;
        }
        String uri = req.getRequestURI();
        Integer limit = limitFor(uri);
        if (limit == null) {
            chain.doFilter(req, res);
            return;
        }
        String ip = req.getRemoteAddr() == null || req.getRemoteAddr().isBlank() ? "unknown" : req.getRemoteAddr();
        String key = ip + "|" + uri;
        long now = System.currentTimeMillis();

        if (buckets.size() > MAX_BUCKETS) {
            buckets.entrySet().removeIf(e -> {
                synchronized (e.getValue()) {
                    prune(e.getValue(), now);
                    return e.getValue().isEmpty();
                }
            });
        }

        Deque<Long> q = buckets.computeIfAbsent(key, k -> new ArrayDeque<>());
        boolean allowed;
        synchronized (q) {
            prune(q, now);
            if (q.size() >= limit) {
                allowed = false;
            } else {
                q.addLast(now);
                allowed = true;
            }
        }
        if (!allowed) {
            res.setStatus(429);
            res.setHeader("Retry-After", "60");
            res.setCharacterEncoding(StandardCharsets.UTF_8.name());
            res.setContentType(MediaType.APPLICATION_JSON_VALUE);
            res.getWriter().write(json.writeValueAsString(Map.of(
                    "status", 429,
                    "message", "Bạn thao tác quá nhanh, vui lòng thử lại sau ít phút.")));
            return;
        }
        chain.doFilter(req, res);
    }

    private Integer limitFor(String uri) {
        return switch (uri) {
            case "/api/auth/login" -> loginLimit;
            case "/api/auth/register" -> registerLimit;
            case "/api/auth/forgot-password", "/api/auth/reset-password", "/api/auth/verify-email/send" -> forgotLimit;
            default -> null;
        };
    }

    private static void prune(Deque<Long> q, long now) {
        while (!q.isEmpty() && now - q.peekFirst() > WINDOW_MS) {
            q.pollFirst();
        }
    }

    /** Hỗ trợ test cô lập giữa các kịch bản kiểm thử. */
    public void clearBuckets() {
        buckets.clear();
    }
}
