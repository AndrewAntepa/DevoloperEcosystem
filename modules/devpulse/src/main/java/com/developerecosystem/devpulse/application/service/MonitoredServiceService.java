package com.developerecosystem.devpulse.application.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.devpulse.application.security.ApiKeyManager;
import com.developerecosystem.devpulse.domain.error.ErrorEvent;
import com.developerecosystem.devpulse.domain.error.ErrorEventRepository;
import com.developerecosystem.devpulse.domain.error.ErrorGroup;
import com.developerecosystem.devpulse.domain.error.ErrorLevel;
import com.developerecosystem.devpulse.domain.error.ErrorStats;
import com.developerecosystem.devpulse.domain.service.MonitoredService;
import com.developerecosystem.devpulse.domain.service.MonitoredServiceRepository;
import com.developerecosystem.shared.pagination.PageQuery;
import com.developerecosystem.shared.project.ProjectAccessApi;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
    private final Optional<ProjectAccessApi> projectAccessApi;

    public MonitoredServiceService(
            MonitoredServiceRepository serviceRepository,
            ErrorEventRepository errorEventRepository,
            ApiKeyManager apiKeyManager,
            Optional<ProjectAccessApi> projectAccessApi
    ) {
        this.serviceRepository = serviceRepository;
        this.errorEventRepository = errorEventRepository;
        this.apiKeyManager = apiKeyManager;
        this.projectAccessApi = projectAccessApi;
    }

    @CacheEvict(
            cacheNames = "monitoringSummary",
            key = "#ownerId + ':' + #projectId",
            condition = "#projectId != null"
    )
    public CreatedService createService(UUID ownerId, UUID projectId, String name) {
        validateProjectReference(ownerId, projectId);
        String apiKey = apiKeyManager.generate();
        MonitoredService service = MonitoredService.create(
                ownerId,
                projectId,
                name,
                apiKeyManager.hash(apiKey)
        );
        return new CreatedService(serviceRepository.save(service), apiKey);
    }

    public CreatedService rotateKey(UUID ownerId, UUID serviceId) {
        MonitoredService service = findOwnedService(ownerId, serviceId);
        String apiKey = apiKeyManager.generate();
        MonitoredService updated = serviceRepository.save(
                service.withApiKeyHash(apiKeyManager.hash(apiKey))
        );
        return new CreatedService(updated, apiKey);
    }

    public void revokeKey(UUID ownerId, UUID serviceId) {
        MonitoredService service = findOwnedService(ownerId, serviceId);
        String unrevealedKey = apiKeyManager.generate();
        serviceRepository.save(service.withApiKeyHash(apiKeyManager.hash(unrevealedKey)));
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
        MonitoredService service = findOwnedService(ownerId, serviceId);
        return errorEventRepository.findLatestByServiceId(service.id(), ERROR_HISTORY_LIMIT);
    }

    @Transactional(readOnly = true)
    public List<ErrorEvent> listErrors(UUID ownerId, UUID serviceId, Integer page, Integer size) {
        MonitoredService service = findOwnedService(ownerId, serviceId);
        PageQuery pageQuery = PageQuery.of(page, size);
        return errorEventRepository.findLatestByServiceId(
                service.id(),
                pageQuery.page(),
                pageQuery.size()
        );
    }

    @Transactional(readOnly = true)
    public List<ErrorEvent> listErrors(
            UUID ownerId,
            UUID serviceId,
            ErrorLevel level,
            Instant from,
            Instant to,
            Integer page,
            Integer size
    ) {
        MonitoredService service = findOwnedService(ownerId, serviceId);
        PageQuery pageQuery = PageQuery.of(page, size);
        return errorEventRepository.searchByServiceId(
                service.id(),
                level,
                from,
                to,
                pageQuery.page(),
                pageQuery.size()
        );
    }

    @Transactional(readOnly = true)
    public List<ErrorGroup> listErrorGroups(
            UUID ownerId,
            UUID serviceId,
            Instant from,
            Instant to
    ) {
        MonitoredService service = findOwnedService(ownerId, serviceId);
        return errorEventRepository.findErrorGroups(service.id(), from, to);
    }

    @Transactional(readOnly = true)
    public ErrorStats getErrorStats(UUID ownerId, UUID serviceId, Instant from, Instant to) {
        MonitoredService service = findOwnedService(ownerId, serviceId);
        Map<ErrorLevel, Long> countsByLevel = errorEventRepository.countByLevel(
                service.id(),
                from,
                to
        );
        long totalErrors = countsByLevel.values().stream()
                .mapToLong(Long::longValue)
                .sum();
        long uniqueGroups = errorEventRepository.countDistinctFingerprints(
                service.id(),
                from,
                to
        );
        return new ErrorStats(countsByLevel, totalErrors, uniqueGroups);
    }

    private MonitoredService findOwnedService(UUID ownerId, UUID serviceId) {
        return serviceRepository.findByIdAndOwnerId(serviceId, ownerId)
                .orElseThrow(() -> new ServiceNotFoundException(serviceId));
    }

    private void validateProjectReference(UUID ownerId, UUID projectId) {
        if (projectId == null) {
            return;
        }
        if (projectAccessApi.isEmpty() || !projectAccessApi.get().isOwnedBy(projectId, ownerId)) {
            throw new InvalidProjectReferenceException(projectId);
        }
    }
}
