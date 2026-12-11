package com.developerecosystem.core.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.developerecosystem.core.domain.user.Role;
import com.developerecosystem.core.domain.user.User;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class JwtTokenProviderTest {

    private static final String SECRET = "unit-test-secret-0123456789abcdef0123456789abcdef";

    private final JwtTokenProvider tokenProvider = new JwtTokenProvider(
            new JwtProperties(SECRET, Duration.ofHours(1))
    );

    @Test
    void issuesAndParsesTokenWithUserClaims() {
        User user = user();

        JwtTokenProvider.JwtClaims claims = tokenProvider
                .parse(tokenProvider.issue(user).token())
                .orElseThrow();

        assertThat(claims.userId()).isEqualTo(user.id());
        assertThat(claims.email()).isEqualTo(user.email());
        assertThat(claims.role()).isEqualTo(Role.USER);
    }

    @Test
    void returnsExpirationInSeconds() {
        long expiresInSeconds = tokenProvider.issue(user()).expiresInSeconds();

        assertThat(expiresInSeconds).isEqualTo(3600);
    }

    @Test
    void rejectsMalformedToken() {
        assertThat(tokenProvider.parse("not-a-jwt")).isEmpty();
    }

    @Test
    void rejectsTokenSignedWithAnotherSecret() {
        JwtTokenProvider otherProvider = new JwtTokenProvider(
                new JwtProperties("another-secret-0123456789abcdef0123456789abcdef", Duration.ofHours(1))
        );

        assertThat(tokenProvider.parse(otherProvider.issue(user()).token())).isEmpty();
    }

    private static User user() {
        return new User(
                UUID.randomUUID(),
                "user@example.com",
                "hash",
                Role.USER,
                Instant.parse("2026-01-01T00:00:00Z")
        );
    }
}
