package com.developerecosystem.safebox.infrastructure.persistence;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.safebox.domain.backup.Backup;
import com.developerecosystem.safebox.domain.backup.BackupRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.PageRequest;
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
    public Optional<Backup> findByIdAndOwnerId(UUID id, UUID ownerId) {
        return backupJpaRepository.findByIdAndOwnerId(id, ownerId)
                .map(BackupJpaEntity::toDomain);
    }

    @Override
    public List<Backup> findAllByOwnerId(UUID ownerId) {
        return toDomain(backupJpaRepository.findAllByOwnerIdOrderByCreatedAtDesc(ownerId));
    }

    @Override
    public List<Backup> findAllByOwnerId(UUID ownerId, int page, int size) {
        return toDomain(backupJpaRepository.findAllByOwnerIdOrderByCreatedAtDesc(
                ownerId,
                PageRequest.of(page, size)
        ));
    }

    @Override
    public List<Backup> findAllByOwnerIdAndProjectId(UUID ownerId, UUID projectId) {
        return toDomain(backupJpaRepository
                .findAllByOwnerIdAndProjectIdOrderByCreatedAtDesc(ownerId, projectId));
    }

    @Override
    public List<Backup> findAllByOwnerIdAndProjectId(
            UUID ownerId,
            UUID projectId,
            int page,
            int size
    ) {
        return toDomain(backupJpaRepository.findAllByOwnerIdAndProjectIdOrderByCreatedAtDesc(
                ownerId,
                projectId,
                PageRequest.of(page, size)
        ));
    }

    private static List<Backup> toDomain(List<BackupJpaEntity> entities) {
        return entities.stream()
                .map(BackupJpaEntity::toDomain)
                .toList();
    }
}
