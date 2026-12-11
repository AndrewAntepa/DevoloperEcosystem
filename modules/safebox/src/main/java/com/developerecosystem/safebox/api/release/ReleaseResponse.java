package com.developerecosystem.safebox.api.release;

import com.developerecosystem.safebox.domain.release.Release;
import java.time.Instant;
import java.util.UUID;

public record ReleaseResponse(
        UUID id,
        UUID ownerId,
        UUID projectId,
        UUID deploymentId,
        String version,
        UUID backupId,
        Instant releasedAt
) {

    public static ReleaseResponse from(Release release) {
        return new ReleaseResponse(
                release.id(),
                release.ownerId(),
                release.projectId(),
                release.deploymentId(),
                release.version(),
                release.backupId(),
                release.releasedAt()
        );
    }
}
