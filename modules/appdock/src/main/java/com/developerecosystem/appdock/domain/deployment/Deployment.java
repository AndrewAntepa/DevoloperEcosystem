package com.developerecosystem.appdock.domain.deployment;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Deployment(
        UUID id,
        UUID ownerId,
        UUID serverId,
        UUID projectId,
        String version,
        DeploymentStatus status,
        Instant deployedAt
) {

    public Deployment {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(ownerId, "ownerId must not be null");
        Objects.requireNonNull(serverId, "serverId must not be null");
        Objects.requireNonNull(version, "version must not be null");
        Objects.requireNonNull(status, "status must not be null");
        Objects.requireNonNull(deployedAt, "deployedAt must not be null");

        version = version.trim();
        if (version.isEmpty() || version.length() > 100) {
            throw new IllegalArgumentException("version must be between 1 and 100 characters");
        }
    }

    public static Deployment create(
            UUID ownerId,
            UUID serverId,
            UUID projectId,
            String version,
            DeploymentStatus status
    ) {
        return new Deployment(
                UUID.randomUUID(),
                ownerId,
                serverId,
                projectId,
                version,
                status,
                Instant.now()
        );
    }
}
