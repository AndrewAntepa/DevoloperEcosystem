package com.developerecosystem.safebox.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReleaseJpaRepository extends JpaRepository<ReleaseJpaEntity, UUID> {

    boolean existsByDeploymentId(UUID deploymentId);

    List<ReleaseJpaEntity> findAllByOwnerIdOrderByReleasedAtDesc(UUID ownerId);

    List<ReleaseJpaEntity> findAllByOwnerIdAndProjectIdOrderByReleasedAtDesc(
            UUID ownerId,
            UUID projectId
    );
}
