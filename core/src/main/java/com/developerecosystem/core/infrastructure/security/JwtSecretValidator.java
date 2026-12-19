package com.developerecosystem.core.infrastructure.security;

import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.stereotype.Component;

@Component
public class JwtSecretValidator {

    public static final String DEFAULT_DEV_SECRET =
            "dev-only-jwt-secret-change-me-0123456789abcdef0123456789abcdef";

    private final JwtProperties properties;
    private final Environment environment;

    public JwtSecretValidator(JwtProperties properties, Environment environment) {
        this.properties = properties;
        this.environment = environment;
    }

    @PostConstruct
    public void validate() {
        validate(environment.acceptsProfiles(Profiles.of("prod")));
    }

    void validate(boolean prodProfile) {
        String secret = properties.secret();
        if (secret == null || secret.isBlank()
                || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "core.jwt.secret must be at least 32 bytes long; set the JWT_SECRET environment variable"
            );
        }
        if (prodProfile && (DEFAULT_DEV_SECRET.equals(secret) || secret.contains("change-me"))) {
            throw new IllegalStateException(
                    "Development JWT secret is not allowed with the 'prod' profile; "
                            + "set JWT_SECRET to a unique production secret of at least 32 bytes"
            );
        }
    }
}
