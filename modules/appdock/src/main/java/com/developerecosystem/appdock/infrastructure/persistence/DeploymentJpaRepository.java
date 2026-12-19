package com.developerecosystem.appdock.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeploymentJpaRepository extends JpaRepository<DeploymentJpaEntity, UUID> {

    Optional<DeploymentJpaEntity> findByIdAndOwnerId(UUID id, UUID ownerId);

    List<DeploymentJpaEntity> findAllByOwnerIdOrderByDeployedAtDesc(UUID ownerId);

    List<DeploymentJpaEntity> findAllByOwnerIdOrderByDeployedAtDesc(UUID ownerId, Pageable pageable);

    List<DeploymentJpaEntity> findAllByOwnerIdAndProjectIdOrderByDeployedAtDesc(
            UUID ownerId,
            UUID projectId
    );

    List<DeploymentJpaEntity> findAllByOwnerIdAndProjectIdOrderByDeployedAtDesc(
            UUID ownerId,
            UUID projectId,
            Pageable pageable
    );

    List<DeploymentJpaEntity> findAllByOwnerIdAndServerIdOrderByDeployedAtDesc(
            UUID ownerId,
            UUID serverId
    );

    List<DeploymentJpaEntity> findAllByOwnerIdAndServerIdOrderByDeployedAtDesc(
            UUID ownerId,
            UUID serverId,
            Pageable pageable
    );

    List<DeploymentJpaEntity> findAllByOwnerIdAndProjectIdAndServerIdOrderByDeployedAtDesc(
            UUID ownerId,
            UUID projectId,
            UUID serverId
    );

    List<DeploymentJpaEntity> findAllByOwnerIdAndProjectIdAndServerIdOrderByDeployedAtDesc(
            UUID ownerId,
            UUID projectId,
            UUID serverId,
            Pageable pageable
    );
}
