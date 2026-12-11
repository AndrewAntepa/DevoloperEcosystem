package com.developerecosystem.safebox.domain.release;

import java.util.List;
import java.util.UUID;

public interface ReleaseRepository {

    Release save(Release release);

    boolean existsByDeploymentId(UUID deploymentId);

    List<Release> findAllByOwnerId(UUID ownerId);

    List<Release> findAllByOwnerIdAndProjectId(UUID ownerId, UUID projectId);
}
