package com.developerecosystem.devvault.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectJpaRepository extends JpaRepository<ProjectJpaEntity, UUID> {

    Optional<ProjectJpaEntity> findByIdAndOwnerId(UUID id, UUID ownerId);

    List<ProjectJpaEntity> findAllByOwnerIdOrderByCreatedAtDesc(UUID ownerId);
}
