package com.example.nom035.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.stereotype.Component;

@Component
public class PasswordResetRateLimiter {
    static final Duration WINDOW = Duration.ofMinutes(15);
    static final int MAX_EMAIL_REQUESTS = 5;
    static final int MAX_IP_REQUESTS = 20;

    private final ConcurrentMap<String, AttemptWindow> attempts = new ConcurrentHashMap<>();
    private final AtomicInteger checks = new AtomicInteger();
    private final Clock clock;

    public PasswordResetRateLimiter() {
        this(Clock.systemUTC());
    }

    PasswordResetRateLimiter(Clock clock) {
        this.clock = clock;
    }

    public boolean allow(String email, String remoteAddress) {
        Instant now = clock.instant();
        boolean emailAllowed = register(
                hashKey("email:" + email.trim().toLowerCase(Locale.ROOT)),
                MAX_EMAIL_REQUESTS,
                now);
        boolean ipAllowed = register(
                hashKey("ip:" + remoteAddress),
                MAX_IP_REQUESTS,
                now);

        if (checks.incrementAndGet() % 100 == 0) {
            attempts.entrySet().removeIf(entry -> entry.getValue().expired(now));
        }
        return emailAllowed && ipAllowed;
    }

    private boolean register(String key, int limit, Instant now) {
        AttemptWindow window = attempts.compute(key, (ignored, current) ->
                current == null || current.expired(now) ? new AttemptWindow(now) : current);
        return window.tryAcquire(limit, now);
    }

    private String hashKey(String key) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(key.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 no está disponible", ex);
        }
    }

    private static final class AttemptWindow {
        private final Instant startedAt;
        private int count;

        private AttemptWindow(Instant startedAt) {
            this.startedAt = startedAt;
        }

        private synchronized boolean tryAcquire(int limit, Instant now) {
            if (expired(now)) {
                return false;
            }
            if (count >= limit) {
                return false;
            }
            count++;
            return true;
        }

        private boolean expired(Instant now) {
            return startedAt.plus(WINDOW).isBefore(now);
        }
    }
}
