package com.developerecosystem.appdock.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ServerJpaRepository extends JpaRepository<ServerJpaEntity, UUID> {

    Optional<ServerJpaEntity> findByIdAndOwnerId(UUID id, UUID ownerId);

    List<ServerJpaEntity> findAllByOwnerIdOrderByCreatedAtDesc(UUID ownerId);
}
