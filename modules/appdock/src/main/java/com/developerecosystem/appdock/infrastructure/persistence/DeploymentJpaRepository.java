package com.developerecosystem.appdock.infrastructure.persistence;

import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeploymentJpaRepository extends JpaRepository<DeploymentJpaEntity, UUID> {

    List<DeploymentJpaEntity> findAllByOwnerIdOrderByDeployedAtDesc(UUID ownerId);

    List<DeploymentJpaEntity> findAllByOwnerIdAndProjectIdOrderByDeployedAtDesc(
            UUID ownerId,
            UUID projectId
    );

    List<DeploymentJpaEntity> findAllByOwnerIdAndServerIdOrderByDeployedAtDesc(
            UUID ownerId,
            UUID serverId
    );

    List<DeploymentJpaEntity> findAllByOwnerIdAndProjectIdAndServerIdOrderByDeployedAtDesc(
            UUID ownerId,
            UUID projectId,
            UUID serverId
    );
}
