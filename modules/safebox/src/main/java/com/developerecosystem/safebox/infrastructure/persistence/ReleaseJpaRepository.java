package com.developerecosystem.safebox.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReleaseJpaRepository extends JpaRepository<ReleaseJpaEntity, UUID> {

    Optional<ReleaseJpaEntity> findByIdAndOwnerId(UUID id, UUID ownerId);

    boolean existsByDeploymentId(UUID deploymentId);

    List<ReleaseJpaEntity> findAllByOwnerIdOrderByReleasedAtDesc(UUID ownerId);

    List<ReleaseJpaEntity> findAllByOwnerIdOrderByReleasedAtDesc(UUID ownerId, Pageable pageable);

    List<ReleaseJpaEntity> findAllByOwnerIdAndProjectIdOrderByReleasedAtDesc(
            UUID ownerId,
            UUID projectId
    );

    List<ReleaseJpaEntity> findAllByOwnerIdAndProjectIdOrderByReleasedAtDesc(
            UUID ownerId,
            UUID projectId,
            Pageable pageable
    );
}
