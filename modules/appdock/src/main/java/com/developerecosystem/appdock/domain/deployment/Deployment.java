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
        Instant deployedAt,
        String logOutput,
        UUID previousDeploymentId
) {

    private static final int MAX_LOG_OUTPUT_LENGTH = 100000;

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
        if (logOutput != null) {
            if (logOutput.isBlank()) {
                logOutput = null;
            } else if (logOutput.length() > MAX_LOG_OUTPUT_LENGTH) {
                throw new IllegalArgumentException(
                        "logOutput must not exceed " + MAX_LOG_OUTPUT_LENGTH + " characters"
                );
            }
        }
    }

    public Deployment(
            UUID id,
            UUID ownerId,
            UUID serverId,
            UUID projectId,
            String version,
            DeploymentStatus status,
            Instant deployedAt
    ) {
        this(id, ownerId, serverId, projectId, version, status, deployedAt, null, null);
    }

    public static Deployment create(
            UUID ownerId,
            UUID serverId,
            UUID projectId,
            String version,
            DeploymentStatus status
    ) {
        return create(ownerId, serverId, projectId, version, status, null, null);
    }

    public static Deployment create(
            UUID ownerId,
            UUID serverId,
            UUID projectId,
            String version,
            DeploymentStatus status,
            String logOutput,
            UUID previousDeploymentId
    ) {
        return new Deployment(
                UUID.randomUUID(),
                ownerId,
                serverId,
                projectId,
                version,
                status,
                Instant.now(),
                logOutput,
                previousDeploymentId
        );
    }

    public Deployment withExecution(DeploymentStatus executedStatus, String executedLogOutput) {
        return new Deployment(
                id,
                ownerId,
                serverId,
                projectId,
                version,
                executedStatus,
                deployedAt,
                executedLogOutput,
                previousDeploymentId
        );
    }
}
