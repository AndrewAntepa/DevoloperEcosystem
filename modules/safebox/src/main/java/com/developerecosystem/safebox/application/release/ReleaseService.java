package com.developerecosystem.safebox.application.release;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.safebox.domain.release.Release;
import com.developerecosystem.safebox.domain.release.ReleaseRepository;
import com.developerecosystem.shared.event.DeploymentCompletedEvent;
import com.developerecosystem.shared.pagination.PageQuery;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@ConditionalOnProperty(prefix = "ecosystem.modules.safebox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ReleaseService {

    private final ReleaseRepository releaseRepository;

    public ReleaseService(ReleaseRepository releaseRepository) {
        this.releaseRepository = releaseRepository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<Release> registerFromDeployment(DeploymentCompletedEvent event) {
        Objects.requireNonNull(event, "event must not be null");

        if (releaseRepository.existsByDeploymentId(event.deploymentId())) {
            return Optional.empty();
        }

        Release release = Release.create(
                event.ownerId(),
                event.projectId(),
                event.deploymentId(),
                event.version(),
                null,
                event.completedAt()
        );
        return Optional.of(releaseRepository.save(release));
    }

    @Transactional(readOnly = true)
    public List<Release> list(UUID ownerId, UUID projectId) {
        if (projectId == null) {
            return releaseRepository.findAllByOwnerId(ownerId);
        }
        return releaseRepository.findAllByOwnerIdAndProjectId(ownerId, projectId);
    }

    @Transactional(readOnly = true)
    public List<Release> list(UUID ownerId, UUID projectId, Integer page, Integer size) {
        PageQuery pageQuery = PageQuery.of(page, size);
        if (projectId == null) {
            return releaseRepository.findAllByOwnerId(
                    ownerId,
                    pageQuery.page(),
                    pageQuery.size()
            );
        }
        return releaseRepository.findAllByOwnerIdAndProjectId(
                ownerId,
                projectId,
                pageQuery.page(),
                pageQuery.size()
        );
    }
}
