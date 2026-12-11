package com.developerecosystem.safebox.domain.backup;

import java.time.Instant;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

public record Backup(
        UUID id,
        UUID ownerId,
        UUID projectId,
        String label,
        String storagePath,
        String checksumSha256,
        Instant createdAt
) {

    public Backup {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(ownerId, "ownerId must not be null");
        Objects.requireNonNull(label, "label must not be null");
        Objects.requireNonNull(storagePath, "storagePath must not be null");
        Objects.requireNonNull(checksumSha256, "checksumSha256 must not be null");
        Objects.requireNonNull(createdAt, "createdAt must not be null");

        label = label.trim();
        if (label.isEmpty() || label.length() > 255) {
            throw new IllegalArgumentException("label must be between 1 and 255 characters");
        }
        storagePath = storagePath.trim();
        if (storagePath.isEmpty() || storagePath.length() > 1024) {
            throw new IllegalArgumentException("storagePath must be between 1 and 1024 characters");
        }
        checksumSha256 = checksumSha256.trim().toLowerCase(Locale.ROOT);
        if (!checksumSha256.matches("[0-9a-f]{64}")) {
            throw new IllegalArgumentException("checksumSha256 must be a SHA-256 hex string");
        }
    }

    public static Backup create(
            UUID ownerId,
            UUID projectId,
            String label,
            String storagePath,
            String checksumSha256
    ) {
        return new Backup(
                UUID.randomUUID(),
                ownerId,
                projectId,
                label,
                storagePath,
                checksumSha256,
                Instant.now()
        );
    }
}
