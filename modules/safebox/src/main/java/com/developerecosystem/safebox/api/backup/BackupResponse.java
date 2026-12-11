package com.developerecosystem.safebox.api.backup;

import com.developerecosystem.safebox.domain.backup.Backup;
import java.time.Instant;
import java.util.UUID;

public record BackupResponse(
        UUID id,
        UUID ownerId,
        UUID projectId,
        String label,
        String storagePath,
        String checksumSha256,
        Instant createdAt
) {

    public static BackupResponse from(Backup backup) {
        return new BackupResponse(
                backup.id(),
                backup.ownerId(),
                backup.projectId(),
                backup.label(),
                backup.storagePath(),
                backup.checksumSha256(),
                backup.createdAt()
        );
    }
}
