package com.developerecosystem.appdock.domain.server;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Server(
        UUID id,
        UUID ownerId,
        String name,
        String host,
        Environment environment,
        Instant createdAt
) {

    public Server {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(ownerId, "ownerId must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(host, "host must not be null");
        Objects.requireNonNull(environment, "environment must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");

        name = name.trim();
        if (name.isEmpty() || name.length() > 255) {
            throw new IllegalArgumentException("name must be between 1 and 255 characters");
        }
        host = host.trim();
        if (host.isEmpty() || host.length() > 255) {
            throw new IllegalArgumentException("host must be between 1 and 255 characters");
        }
    }

    public static Server create(UUID ownerId, String name, String host, Environment environment) {
        return new Server(
                UUID.randomUUID(),
                ownerId,
                name,
                host,
                environment,
                Instant.now()
        );
    }
}
