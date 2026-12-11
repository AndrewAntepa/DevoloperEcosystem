package com.developerecosystem.devpulse.infrastructure.persistence;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.devpulse.domain.service.MonitoredService;
import com.developerecosystem.devpulse.domain.service.MonitoredServiceRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Repository;

@Repository
@ConditionalOnProperty(prefix = "ecosystem.modules.devpulse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MonitoredServiceRepositoryAdapter implements MonitoredServiceRepository {

    private final MonitoredServiceJpaRepository serviceJpaRepository;

    public MonitoredServiceRepositoryAdapter(MonitoredServiceJpaRepository serviceJpaRepository) {
        this.serviceJpaRepository = serviceJpaRepository;
    }

    @Override
    public MonitoredService save(MonitoredService service) {
        return serviceJpaRepository.save(MonitoredServiceJpaEntity.fromDomain(service)).toDomain();
    }

    @Override
    public Optional<MonitoredService> findByIdAndOwnerId(UUID id, UUID ownerId) {
        return serviceJpaRepository.findByIdAndOwnerId(id, ownerId)
                .map(MonitoredServiceJpaEntity::toDomain);
    }

    @Override
    public Optional<MonitoredService> findByApiKeyHash(String apiKeyHash) {
        return serviceJpaRepository.findByApiKeyHash(apiKeyHash)
                .map(MonitoredServiceJpaEntity::toDomain);
    }

    @Override
    public List<MonitoredService> findAllByOwnerId(UUID ownerId) {
        return serviceJpaRepository.findAllByOwnerIdOrderByCreatedAtDesc(ownerId).stream()
                .map(MonitoredServiceJpaEntity::toDomain)
                .toList();
    }

    @Override
    public List<MonitoredService> findAllByOwnerIdAndProjectId(UUID ownerId, UUID projectId) {
        return serviceJpaRepository
                .findAllByOwnerIdAndProjectIdOrderByCreatedAtDesc(ownerId, projectId).stream()
                .map(MonitoredServiceJpaEntity::toDomain)
                .toList();
    }

    @Override
    public List<MonitoredService> findAllByProjectId(UUID projectId) {
        return serviceJpaRepository.findAllByProjectId(projectId).stream()
                .map(MonitoredServiceJpaEntity::toDomain)
                .toList();
    }
}
