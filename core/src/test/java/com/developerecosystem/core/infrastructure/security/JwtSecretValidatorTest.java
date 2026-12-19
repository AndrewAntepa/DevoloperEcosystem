package com.developerecosystem.core.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Duration;
import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

class JwtSecretValidatorTest {

    @Test
    void rejectsDevelopmentDefaultSecretInProdProfile() {
        JwtSecretValidator validator = validator(
                "prod",
                JwtSecretValidator.DEFAULT_DEV_SECRET
        );

        assertThatThrownBy(validator::validate)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET")
                .hasMessageContaining("prod");
    }

    @Test
    void rejectsShortOrBlankSecretAtStartup() {
        assertThatThrownBy(() -> new JwtProperties("short", Duration.ofHours(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least 32 bytes");
        assertThatThrownBy(() -> new JwtProperties(" ", Duration.ofHours(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("at least 32 bytes");
    }

    @Test
    void acceptsUniqueProductionSecretInProdProfile() {
        JwtSecretValidator validator = validator(
                "prod",
                "production-secret-0123456789abcdef0123456789abcdef"
        );

        assertThatCode(validator::validate).doesNotThrowAnyException();
    }

    @Test
    void allowsDevelopmentDefaultOutsideProdProfile() {
        JwtSecretValidator validator = validator(
                "local",
                JwtSecretValidator.DEFAULT_DEV_SECRET
        );

        assertThatCode(validator::validate).doesNotThrowAnyException();
    }

    private static JwtSecretValidator validator(String profile, String secret) {
        MockEnvironment environment = new MockEnvironment();
        environment.setActiveProfiles(profile);
        return new JwtSecretValidator(
                new JwtProperties(secret, Duration.ofHours(1)),
                environment
        );
    }
}
