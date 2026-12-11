package com.developerecosystem.shared.event;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record DeploymentCompletedEvent(
        UUID deploymentId,
        UUID projectId,
        UUID serverId,
        UUID ownerId,
        String version,
        Instant completedAt
) {

    public DeploymentCompletedEvent {
        Objects.requireNonNull(deploymentId, "deploymentId must not be null");
        Objects.requireNonNull(serverId, "serverId must not be null");
        Objects.requireNonNull(ownerId, "ownerId must not be null");
        Objects.requireNonNull(version, "version must not be null");
        Objects.requireNonNull(completedAt, "completedAt must not be null");

        version = version.trim();
        if (version.isEmpty()) {
            throw new IllegalArgumentException("version must not be blank");
        }
    }
}
