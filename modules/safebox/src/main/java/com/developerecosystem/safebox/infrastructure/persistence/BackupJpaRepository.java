package com.developerecosystem.safebox.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BackupJpaRepository extends JpaRepository<BackupJpaEntity, UUID> {

    Optional<BackupJpaEntity> findByIdAndOwnerId(UUID id, UUID ownerId);

    List<BackupJpaEntity> findAllByOwnerIdOrderByCreatedAtDesc(UUID ownerId);

    List<BackupJpaEntity> findAllByOwnerIdOrderByCreatedAtDesc(UUID ownerId, Pageable pageable);

    List<BackupJpaEntity> findAllByOwnerIdAndProjectIdOrderByCreatedAtDesc(
            UUID ownerId,
            UUID projectId
    );

    List<BackupJpaEntity> findAllByOwnerIdAndProjectIdOrderByCreatedAtDesc(
            UUID ownerId,
            UUID projectId,
            Pageable pageable
    );
}
