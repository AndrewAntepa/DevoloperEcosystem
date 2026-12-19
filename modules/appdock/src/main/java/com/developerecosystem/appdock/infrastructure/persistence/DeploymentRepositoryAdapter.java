package com.developerecosystem.appdock.infrastructure.persistence;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.appdock.domain.deployment.Deployment;
import com.developerecosystem.appdock.domain.deployment.DeploymentRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "ecosystem.modules.appdock", name = "enabled", havingValue = "true", matchIfMissing = true)
public class DeploymentRepositoryAdapter implements DeploymentRepository {

    private final DeploymentJpaRepository deploymentJpaRepository;

    public DeploymentRepositoryAdapter(DeploymentJpaRepository deploymentJpaRepository) {
        this.deploymentJpaRepository = deploymentJpaRepository;
    }

    @Override
    public Deployment save(Deployment deployment) {
        return deploymentJpaRepository.save(DeploymentJpaEntity.fromDomain(deployment)).toDomain();
    }

    @Override
    public Optional<Deployment> findByIdAndOwnerId(UUID id, UUID ownerId) {
        return deploymentJpaRepository.findByIdAndOwnerId(id, ownerId)
                .map(DeploymentJpaEntity::toDomain);
    }

    @Override
    public List<Deployment> findAll(UUID ownerId, UUID projectId, UUID serverId) {
        List<DeploymentJpaEntity> entities;

        if (projectId == null && serverId == null) {
            entities = deploymentJpaRepository.findAllByOwnerIdOrderByDeployedAtDesc(ownerId);
        } else if (projectId != null && serverId == null) {
            entities = deploymentJpaRepository
                    .findAllByOwnerIdAndProjectIdOrderByDeployedAtDesc(ownerId, projectId);
        } else if (projectId == null) {
            entities = deploymentJpaRepository
                    .findAllByOwnerIdAndServerIdOrderByDeployedAtDesc(ownerId, serverId);
        } else {
            entities = deploymentJpaRepository
                    .findAllByOwnerIdAndProjectIdAndServerIdOrderByDeployedAtDesc(
                            ownerId,
                            projectId,
                            serverId
                    );
        }

        return toDomain(entities);
    }

    @Override
    public List<Deployment> findAll(
            UUID ownerId,
            UUID projectId,
            UUID serverId,
            int page,
            int size
    ) {
        Pageable pageable = PageRequest.of(page, size);
        List<DeploymentJpaEntity> entities;

        if (projectId == null && serverId == null) {
            entities = deploymentJpaRepository
                    .findAllByOwnerIdOrderByDeployedAtDesc(ownerId, pageable);
        } else if (projectId != null && serverId == null) {
            entities = deploymentJpaRepository
                    .findAllByOwnerIdAndProjectIdOrderByDeployedAtDesc(
                            ownerId,
                            projectId,
                            pageable
                    );
        } else if (projectId == null) {
            entities = deploymentJpaRepository
                    .findAllByOwnerIdAndServerIdOrderByDeployedAtDesc(
                            ownerId,
                            serverId,
                            pageable
                    );
        } else {
            entities = deploymentJpaRepository
                    .findAllByOwnerIdAndProjectIdAndServerIdOrderByDeployedAtDesc(
                            ownerId,
                            projectId,
                            serverId,
                            pageable
                    );
        }

        return toDomain(entities);
    }

    private static List<Deployment> toDomain(List<DeploymentJpaEntity> entities) {
        return entities.stream()
                .map(DeploymentJpaEntity::toDomain)
                .toList();
    }
}
