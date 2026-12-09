package com.example.nom035.security;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class MigratingPasswordEncoderTest {
    private final MigratingPasswordEncoder encoder = new MigratingPasswordEncoder();

    @Test
    void encodesNewPasswordsWithBcrypt() {
        String encoded = encoder.encode("ClaveNuevaSegura123");

        assertThat(encoded).startsWith("$2a$");
        assertThat(encoder.matches("ClaveNuevaSegura123", encoded)).isTrue();
        assertThat(encoder.matches("clave-incorrecta", encoded)).isFalse();
        assertThat(encoder.upgradeEncoding(encoded)).isFalse();
    }

    @Test
    void acceptsLegacyPlaintextOnlyForMigration() {
        String legacy = "admin123";

        assertThat(encoder.matches(legacy, legacy)).isTrue();
        assertThat(encoder.matches("incorrecta", legacy)).isFalse();
        assertThat(encoder.upgradeEncoding(legacy)).isTrue();
    }
}
