package com.developerecosystem.devpulse.domain.service;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record MonitoredService(
        UUID id,
        UUID ownerId,
        UUID projectId,
        String name,
        String apiKeyHash,
        Instant createdAt
) {

    public MonitoredService {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(ownerId, "ownerId must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(apiKeyHash, "apiKeyHash must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");

        name = name.trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (name.length() > 255) {
            throw new IllegalArgumentException("name must not exceed 255 characters");
        }
        if (apiKeyHash.isBlank()) {
            throw new IllegalArgumentException("apiKeyHash must not be blank");
        }
    }

    public MonitoredService withApiKeyHash(String newApiKeyHash) {
        return new MonitoredService(id, ownerId, projectId, name, newApiKeyHash, createdAt);
    }

    public static MonitoredService create(
            UUID ownerId,
            UUID projectId,
            String name,
            String apiKeyHash
    ) {
        return new MonitoredService(
                UUID.randomUUID(),
                ownerId,
                projectId,
                name,
                apiKeyHash,
                Instant.now()
        );
    }
}
