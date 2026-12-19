package com.developerecosystem.safebox.domain.backup;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BackupRepository {

    Backup save(Backup backup);

    Optional<Backup> findByIdAndOwnerId(UUID id, UUID ownerId);

    List<Backup> findAllByOwnerId(UUID ownerId);

    List<Backup> findAllByOwnerId(UUID ownerId, int page, int size);

    List<Backup> findAllByOwnerIdAndProjectId(UUID ownerId, UUID projectId);

    List<Backup> findAllByOwnerIdAndProjectId(UUID ownerId, UUID projectId, int page, int size);
}
