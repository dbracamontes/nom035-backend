package com.example.nom035.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import org.junit.jupiter.api.Test;

class PasswordResetRateLimiterTest {
    @Test
    void limitsRepeatedRequestsForTheSameEmail() {
        PasswordResetRateLimiter limiter =
                new PasswordResetRateLimiter(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));

        for (int i = 0; i < PasswordResetRateLimiter.MAX_EMAIL_REQUESTS; i++) {
            assertThat(limiter.allow("person@example.com", "192.0.2." + i)).isTrue();
        }

        assertThat(limiter.allow("person@example.com", "192.0.2.100")).isFalse();
    }

    @Test
    void normalizesEmailCaseForTheLimit() {
        PasswordResetRateLimiter limiter =
                new PasswordResetRateLimiter(Clock.fixed(Instant.EPOCH, ZoneOffset.UTC));

        for (int i = 0; i < PasswordResetRateLimiter.MAX_EMAIL_REQUESTS; i++) {
            assertThat(limiter.allow(
                    i % 2 == 0 ? "Person@Example.com" : "person@example.com",
                    "192.0.2." + i)).isTrue();
        }

        assertThat(limiter.allow("PERSON@EXAMPLE.COM", "192.0.2.200")).isFalse();
    }
}
