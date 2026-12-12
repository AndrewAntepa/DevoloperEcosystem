package com.developerecosystem.devpulse.application.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.devpulse.application.security.ApiKeyManager;
import com.developerecosystem.devpulse.domain.error.ErrorEvent;
import com.developerecosystem.devpulse.domain.error.ErrorEventRepository;
import com.developerecosystem.devpulse.domain.service.MonitoredService;
import com.developerecosystem.devpulse.domain.service.MonitoredServiceRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@ConditionalOnProperty(prefix = "ecosystem.modules.devpulse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class MonitoredServiceService {

    static final int ERROR_HISTORY_LIMIT = 100;

    private final MonitoredServiceRepository serviceRepository;
    private final ErrorEventRepository errorEventRepository;
    private final ApiKeyManager apiKeyManager;

    public MonitoredServiceService(
            MonitoredServiceRepository serviceRepository,
            ErrorEventRepository errorEventRepository,
            ApiKeyManager apiKeyManager
    ) {
        this.serviceRepository = serviceRepository;
        this.errorEventRepository = errorEventRepository;
        this.apiKeyManager = apiKeyManager;
    }

    @CacheEvict(
            cacheNames = "monitoringSummary",
            key = "#projectId",
            condition = "#projectId != null"
    )
    public CreatedService createService(UUID ownerId, UUID projectId, String name) {
        String apiKey = apiKeyManager.generate();
        MonitoredService service = MonitoredService.create(
                ownerId,
                projectId,
                name,
                apiKeyManager.hash(apiKey)
        );
        return new CreatedService(serviceRepository.save(service), apiKey);
    }

    @Transactional(readOnly = true)
    public List<MonitoredService> listServices(UUID ownerId, UUID projectId) {
        if (projectId == null) {
            return serviceRepository.findAllByOwnerId(ownerId);
        }
        return serviceRepository.findAllByOwnerIdAndProjectId(ownerId, projectId);
    }

    @Transactional(readOnly = true)
    public List<ErrorEvent> listErrors(UUID ownerId, UUID serviceId) {
        MonitoredService service = serviceRepository.findByIdAndOwnerId(serviceId, ownerId)
                .orElseThrow(() -> new ServiceNotFoundException(serviceId));

        return errorEventRepository.findLatestByServiceId(service.id(), ERROR_HISTORY_LIMIT);
    }
}
