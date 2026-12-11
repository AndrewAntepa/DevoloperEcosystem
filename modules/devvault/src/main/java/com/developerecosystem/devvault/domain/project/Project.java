package com.developerecosystem.devvault.domain.project;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Project(
        UUID id,
        UUID ownerId,
        String name,
        String description,
        String repoUrl,
        Instant createdAt,
        Instant updatedAt
) {

    public Project {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(ownerId, "ownerId must not be null");
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");
        Objects.requireNonNull(updatedAt, "updatedAt must not be null");

        name = name.trim();
        if (name.isEmpty()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (name.length() > 255) {
            throw new IllegalArgumentException("name must not exceed 255 characters");
        }
        description = normalizeNullable(description);
        repoUrl = normalizeNullable(repoUrl);
    }

    public static Project create(UUID ownerId, String name, String description, String repoUrl) {
        Instant now = Instant.now();
        return new Project(
                UUID.randomUUID(),
                ownerId,
                name,
                description,
                repoUrl,
                now,
                now
        );
    }

    public Project update(String name, String description, String repoUrl, Instant updatedAt) {
        return new Project(
                id,
                ownerId,
                name,
                description,
                repoUrl,
                createdAt,
                updatedAt
        );
    }

    private static String normalizeNullable(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
