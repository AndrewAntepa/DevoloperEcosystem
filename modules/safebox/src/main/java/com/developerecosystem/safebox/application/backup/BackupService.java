package com.developerecosystem.safebox.application.backup;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.safebox.domain.backup.Backup;
import com.developerecosystem.safebox.domain.backup.BackupRepository;
import com.developerecosystem.shared.pagination.PageQuery;
import com.developerecosystem.shared.project.ProjectAccessApi;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@ConditionalOnProperty(prefix = "ecosystem.modules.safebox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class BackupService {

    private final BackupRepository backupRepository;
    private final Optional<ProjectAccessApi> projectAccessApi;

    public BackupService(
            BackupRepository backupRepository,
            Optional<ProjectAccessApi> projectAccessApi
    ) {
        this.backupRepository = backupRepository;
        this.projectAccessApi = projectAccessApi;
    }

    public Backup create(
            UUID ownerId,
            UUID projectId,
            String label,
            String storagePath,
            String checksumSha256
    ) {
        validateProjectReference(ownerId, projectId);
        return backupRepository.save(Backup.create(
                ownerId,
                projectId,
                label,
                storagePath,
                checksumSha256
        ));
    }

    @Transactional(readOnly = true)
    public List<Backup> list(UUID ownerId, UUID projectId) {
        if (projectId == null) {
            return backupRepository.findAllByOwnerId(ownerId);
        }
        return backupRepository.findAllByOwnerIdAndProjectId(ownerId, projectId);
    }

    @Transactional(readOnly = true)
    public List<Backup> list(UUID ownerId, UUID projectId, Integer page, Integer size) {
        PageQuery pageQuery = PageQuery.of(page, size);
        if (projectId == null) {
            return backupRepository.findAllByOwnerId(
                    ownerId,
                    pageQuery.page(),
                    pageQuery.size()
            );
        }
        return backupRepository.findAllByOwnerIdAndProjectId(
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
}
