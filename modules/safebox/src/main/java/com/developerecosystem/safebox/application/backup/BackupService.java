package com.developerecosystem.safebox.application.backup;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.safebox.domain.backup.Backup;
import com.developerecosystem.safebox.domain.backup.BackupRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@ConditionalOnProperty(prefix = "ecosystem.modules.safebox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class BackupService {

    private final BackupRepository backupRepository;

    public BackupService(BackupRepository backupRepository) {
        this.backupRepository = backupRepository;
    }

    public Backup create(
            UUID ownerId,
            UUID projectId,
            String label,
            String storagePath,
            String checksumSha256
    ) {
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
}
