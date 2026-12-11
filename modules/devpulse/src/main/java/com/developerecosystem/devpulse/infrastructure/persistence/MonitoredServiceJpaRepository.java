package com.developerecosystem.devpulse.infrastructure.persistence;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MonitoredServiceJpaRepository extends JpaRepository<MonitoredServiceJpaEntity, UUID> {

    Optional<MonitoredServiceJpaEntity> findByIdAndOwnerId(UUID id, UUID ownerId);

    Optional<MonitoredServiceJpaEntity> findByApiKeyHash(String apiKeyHash);

    List<MonitoredServiceJpaEntity> findAllByOwnerIdOrderByCreatedAtDesc(UUID ownerId);

    List<MonitoredServiceJpaEntity> findAllByOwnerIdAndProjectIdOrderByCreatedAtDesc(
            UUID ownerId,
            UUID projectId
    );

    List<MonitoredServiceJpaEntity> findAllByProjectId(UUID projectId);
}
