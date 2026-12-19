package com.developerecosystem.core.infrastructure.security;

import com.developerecosystem.core.application.auth.TokenIssuer;
import com.developerecosystem.core.domain.user.Role;
import com.developerecosystem.core.domain.user.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Optional;
import java.util.UUID;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Component;

@Component
public class JwtTokenProvider implements TokenIssuer {

    private static final String EXPECTED_ALGORITHM = "HS256";

    private final SecretKey secretKey;
    private final Duration expiration;

    public JwtTokenProvider(JwtProperties properties) {
        this.secretKey = Keys.hmacShaKeyFor(properties.secret().getBytes(StandardCharsets.UTF_8));
        this.expiration = properties.expiration();
    }

    @Override
    public IssuedToken issue(User user) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(expiration);

        String token = Jwts.builder()
                .subject(user.id().toString())
                .claim("email", user.email())
                .claim("role", user.role().name())
                .issuedAt(Date.from(issuedAt))
                .expiration(Date.from(expiresAt))
                .signWith(secretKey, Jwts.SIG.HS256)
                .compact();

        return new IssuedToken(token, expiration.toSeconds());
    }

    public Optional<JwtClaims> parse(String token) {
        try {
            Jws<Claims> jws = Jwts.parser()
                    .verifyWith(secretKey)
                    .build()
                    .parseSignedClaims(token);

            if (!EXPECTED_ALGORITHM.equals(jws.getHeader().getAlgorithm())) {
                return Optional.empty();
            }

            Claims claims = jws.getPayload();
            String subject = claims.getSubject();
            String email = claims.get("email", String.class);
            String role = claims.get("role", String.class);

            if (subject == null || email == null || role == null
                    || claims.getExpiration() == null || claims.getIssuedAt() == null) {
                return Optional.empty();
            }

            return Optional.of(new JwtClaims(
                    UUID.fromString(subject),
                    email,
                    Role.valueOf(role)
            ));
        } catch (JwtException | IllegalArgumentException exception) {
            return Optional.empty();
        }
    }

    public record JwtClaims(UUID userId, String email, Role role) {
    }
}
