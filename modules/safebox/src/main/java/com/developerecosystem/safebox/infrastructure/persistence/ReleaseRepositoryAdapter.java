package com.developerecosystem.safebox.infrastructure.persistence;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.safebox.domain.release.Release;
import com.developerecosystem.safebox.domain.release.ReleaseRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "ecosystem.modules.safebox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ReleaseRepositoryAdapter implements ReleaseRepository {

    private final ReleaseJpaRepository releaseJpaRepository;

    public ReleaseRepositoryAdapter(ReleaseJpaRepository releaseJpaRepository) {
        this.releaseJpaRepository = releaseJpaRepository;
    }

    @Override
    public Release save(Release release) {
        return releaseJpaRepository.save(ReleaseJpaEntity.fromDomain(release)).toDomain();
    }

    @Override
    public boolean existsByDeploymentId(UUID deploymentId) {
        return releaseJpaRepository.existsByDeploymentId(deploymentId);
    }

    @Override
    public List<Release> findAllByOwnerId(UUID ownerId) {
        return releaseJpaRepository.findAllByOwnerIdOrderByReleasedAtDesc(ownerId).stream()
                .map(ReleaseJpaEntity::toDomain)
                .toList();
    }

    @Override
    public List<Release> findAllByOwnerIdAndProjectId(UUID ownerId, UUID projectId) {
        return releaseJpaRepository
                .findAllByOwnerIdAndProjectIdOrderByReleasedAtDesc(ownerId, projectId).stream()
                .map(ReleaseJpaEntity::toDomain)
                .toList();
    }
}
