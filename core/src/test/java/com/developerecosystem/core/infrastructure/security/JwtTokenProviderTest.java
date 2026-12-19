package com.developerecosystem.core.infrastructure.security;

import static org.assertj.core.api.Assertions.assertThat;

import com.developerecosystem.core.domain.user.Role;
import com.developerecosystem.core.domain.user.User;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;
import javax.crypto.SecretKey;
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
    void issuesTokenSignedWithHs256() {
        String token = tokenProvider.issue(user()).token();

        io.jsonwebtoken.Jws<io.jsonwebtoken.Claims> parsed = Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token);

        assertThat(parsed.getHeader().getAlgorithm()).isEqualTo("HS256");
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

    @Test
    void rejectsExpiredToken() {
        User user = user();
        SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
        Instant now = Instant.now();
        String expired = Jwts.builder()
                .subject(user.id().toString())
                .claim("email", user.email())
                .claim("role", user.role().name())
                .issuedAt(Date.from(now.minus(Duration.ofHours(2))))
                .expiration(Date.from(now.minus(Duration.ofHours(1))))
                .signWith(key, Jwts.SIG.HS256)
                .compact();

        assertThat(tokenProvider.parse(expired)).isEmpty();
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
