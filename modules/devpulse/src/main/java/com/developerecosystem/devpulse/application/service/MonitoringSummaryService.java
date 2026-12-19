package com.developerecosystem.devpulse.application.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.devpulse.api.MonitoringSummaryApi;
import com.developerecosystem.devpulse.api.MonitoringSummaryApi.MonitoringSummary;
import com.developerecosystem.devpulse.domain.error.ErrorEventRepository;
import com.developerecosystem.devpulse.domain.service.MonitoredService;
import com.developerecosystem.devpulse.domain.service.MonitoredServiceRepository;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
@ConditionalOnProperty(prefix = "ecosystem.modules.devpulse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MonitoringSummaryService implements MonitoringSummaryApi {

    private final MonitoredServiceRepository serviceRepository;
    private final ErrorEventRepository errorEventRepository;

    public MonitoringSummaryService(
            MonitoredServiceRepository serviceRepository,
            ErrorEventRepository errorEventRepository
    ) {
        this.serviceRepository = serviceRepository;
        this.errorEventRepository = errorEventRepository;
    }

    @Override
    @Cacheable(
            cacheNames = "monitoringSummary",
            key = "#projectId",
            condition = "#projectId != null"
    )
    public MonitoringSummary getSummary(UUID projectId) {
        Objects.requireNonNull(projectId, "projectId must not be null");
        return summarize(projectId, serviceRepository.findAllByProjectId(projectId));
    }

    @Override
    @Cacheable(
            cacheNames = "monitoringSummary",
            key = "#ownerId + ':' + #projectId",
            condition = "#ownerId != null && #projectId != null"
    )
    public MonitoringSummary getSummary(UUID ownerId, UUID projectId) {
        Objects.requireNonNull(ownerId, "ownerId must not be null");
        Objects.requireNonNull(projectId, "projectId must not be null");
        return summarize(
                projectId,
                serviceRepository.findAllByOwnerIdAndProjectId(ownerId, projectId)
        );
    }

    private MonitoringSummary summarize(UUID projectId, List<MonitoredService> services) {
        long errorCount = services.isEmpty()
                ? 0
                : errorEventRepository.countByServiceIdIn(
                        services.stream().map(MonitoredService::id).toList()
                );

        return new MonitoringSummary(projectId, services.size(), errorCount);
    }
}
