package com.developerecosystem.safebox.domain.release;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record Release(
        UUID id,
        UUID ownerId,
        UUID projectId,
        UUID deploymentId,
        String version,
        UUID backupId,
        Instant releasedAt
) {

    public Release {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(ownerId, "ownerId must not be null");
        Objects.requireNonNull(version, "version must not be null");
        Objects.requireNonNull(releasedAt, "releasedAt must not be null");

        version = version.trim();
        if (version.isEmpty() || version.length() > 100) {
            throw new IllegalArgumentException("version must be between 1 and 100 characters");
        }
    }

    public static Release create(
            UUID ownerId,
            UUID projectId,
            UUID deploymentId,
            String version,
            UUID backupId,
            Instant releasedAt
    ) {
        return new Release(
                UUID.randomUUID(),
                ownerId,
                projectId,
                deploymentId,
                version,
                backupId,
                releasedAt
        );
    }
}
