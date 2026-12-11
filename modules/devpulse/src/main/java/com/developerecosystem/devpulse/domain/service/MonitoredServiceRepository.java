package com.developerecosystem.devpulse.domain.service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MonitoredServiceRepository {

    MonitoredService save(MonitoredService service);

    Optional<MonitoredService> findByIdAndOwnerId(UUID id, UUID ownerId);

    Optional<MonitoredService> findByApiKeyHash(String apiKeyHash);

    List<MonitoredService> findAllByOwnerId(UUID ownerId);

    List<MonitoredService> findAllByOwnerIdAndProjectId(UUID ownerId, UUID projectId);

    List<MonitoredService> findAllByProjectId(UUID projectId);
}
