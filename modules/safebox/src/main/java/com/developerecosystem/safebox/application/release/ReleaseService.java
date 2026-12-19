package com.developerecosystem.safebox.application.release;

import com.developerecosystem.safebox.application.backup.BackupNotFoundException;
import com.developerecosystem.safebox.application.backup.InvalidProjectReferenceException;
import com.developerecosystem.safebox.domain.backup.BackupRepository;
import com.developerecosystem.safebox.domain.release.Release;
import com.developerecosystem.safebox.domain.release.ReleaseRepository;
import com.developerecosystem.shared.event.DeploymentCompletedEvent;
import com.developerecosystem.shared.pagination.PageQuery;
import com.developerecosystem.shared.project.ProjectAccessApi;
import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@ConditionalOnProperty(prefix = "ecosystem.modules.safebox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ReleaseService {

    private final ReleaseRepository releaseRepository;
    private final BackupRepository backupRepository;
    private final Optional<ProjectAccessApi> projectAccessApi;

    public ReleaseService(
            ReleaseRepository releaseRepository,
            BackupRepository backupRepository,
            Optional<ProjectAccessApi> projectAccessApi
    ) {
        this.releaseRepository = releaseRepository;
        this.backupRepository = backupRepository;
        this.projectAccessApi = projectAccessApi;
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

    public Release createRelease(
            UUID ownerId,
            UUID projectId,
            String version,
            UUID backupId,
            String summary,
            String newFeatures,
            String bugFixes,
            String knownIssues
    ) {
        validateProjectReference(ownerId, projectId);
        validateBackupReference(ownerId, backupId);
        Release release = Release.createManual(
                ownerId,
                projectId,
                version,
                backupId,
                summary,
                newFeatures,
                bugFixes,
                knownIssues
        );
        return releaseRepository.save(release);
    }

    public Release updatePatchNote(
            UUID ownerId,
            UUID releaseId,
            String summary,
            String newFeatures,
            String bugFixes,
            String knownIssues
    ) {
        Release release = releaseRepository.findByIdAndOwnerId(releaseId, ownerId)
                .orElseThrow(() -> new ReleaseNotFoundException(releaseId));
        Release updated = release.withPatchNote(
                summary,
                newFeatures,
                bugFixes,
                knownIssues,
                Instant.now()
        );
        return releaseRepository.save(updated);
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

    private void validateProjectReference(UUID ownerId, UUID projectId) {
        if (projectId == null) {
            return;
        }
        if (projectAccessApi.isEmpty() || !projectAccessApi.get().isOwnedBy(projectId, ownerId)) {
            throw new InvalidProjectReferenceException(projectId);
        }
    }

    private void validateBackupReference(UUID ownerId, UUID backupId) {
        if (backupId == null) {
            return;
        }
        if (backupRepository.findByIdAndOwnerId(backupId, ownerId).isEmpty()) {
            throw new BackupNotFoundException(backupId);
        }
    }
}
