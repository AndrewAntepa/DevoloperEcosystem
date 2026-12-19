package com.developerecosystem.safebox.domain.release;

import java.util.List;
import java.util.UUID;

public interface ReleaseRepository {

    Release save(Release release);

    boolean existsByDeploymentId(UUID deploymentId);

    List<Release> findAllByOwnerId(UUID ownerId);

    List<Release> findAllByOwnerId(UUID ownerId, int page, int size);

    List<Release> findAllByOwnerIdAndProjectId(UUID ownerId, UUID projectId);

    List<Release> findAllByOwnerIdAndProjectId(UUID ownerId, UUID projectId, int page, int size);
}
