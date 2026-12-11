package com.developerecosystem.safebox.infrastructure.persistence;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.safebox.domain.backup.Backup;
import com.developerecosystem.safebox.domain.backup.BackupRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "ecosystem.modules.safebox", name = "enabled", havingValue = "true", matchIfMissing = true)
public class BackupRepositoryAdapter implements BackupRepository {

    private final BackupJpaRepository backupJpaRepository;

    public BackupRepositoryAdapter(BackupJpaRepository backupJpaRepository) {
        this.backupJpaRepository = backupJpaRepository;
    }

    @Override
    public Backup save(Backup backup) {
        return backupJpaRepository.save(BackupJpaEntity.fromDomain(backup)).toDomain();
    }

    @Override
    public List<Backup> findAllByOwnerId(UUID ownerId) {
        return backupJpaRepository.findAllByOwnerIdOrderByCreatedAtDesc(ownerId).stream()
                .map(BackupJpaEntity::toDomain)
                .toList();
    }

    @Override
    public List<Backup> findAllByOwnerIdAndProjectId(UUID ownerId, UUID projectId) {
        return backupJpaRepository
                .findAllByOwnerIdAndProjectIdOrderByCreatedAtDesc(ownerId, projectId).stream()
                .map(BackupJpaEntity::toDomain)
                .toList();
    }
}
