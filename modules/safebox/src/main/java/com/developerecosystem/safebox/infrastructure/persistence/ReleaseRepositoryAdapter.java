package com.developerecosystem.safebox.infrastructure.persistence;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.safebox.domain.release.Release;
import com.developerecosystem.safebox.domain.release.ReleaseRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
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
    public Optional<Release> findByIdAndOwnerId(UUID id, UUID ownerId) {
        return releaseJpaRepository.findByIdAndOwnerId(id, ownerId)
                .map(ReleaseJpaEntity::toDomain);
    }

    @Override
    public boolean existsByDeploymentId(UUID deploymentId) {
        return releaseJpaRepository.existsByDeploymentId(deploymentId);
    }

    @Override
    public List<Release> findAllByOwnerId(UUID ownerId) {
        return toDomain(releaseJpaRepository.findAllByOwnerIdOrderByReleasedAtDesc(ownerId));
    }

    @Override
    public List<Release> findAllByOwnerId(UUID ownerId, int page, int size) {
        return toDomain(releaseJpaRepository.findAllByOwnerIdOrderByReleasedAtDesc(
                ownerId,
                PageRequest.of(page, size)
        ));
    }

    @Override
    public List<Release> findAllByOwnerIdAndProjectId(UUID ownerId, UUID projectId) {
        return toDomain(releaseJpaRepository
                .findAllByOwnerIdAndProjectIdOrderByReleasedAtDesc(ownerId, projectId));
    }

    @Override
    public List<Release> findAllByOwnerIdAndProjectId(
            UUID ownerId,
            UUID projectId,
            int page,
            int size
    ) {
        return toDomain(releaseJpaRepository.findAllByOwnerIdAndProjectIdOrderByReleasedAtDesc(
                ownerId,
                projectId,
                PageRequest.of(page, size)
        ));
    }

    private static List<Release> toDomain(List<ReleaseJpaEntity> entities) {
        return entities.stream()
                .map(ReleaseJpaEntity::toDomain)
                .toList();
    }
}
