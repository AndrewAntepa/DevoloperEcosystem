package com.developerecosystem.devpulse.application.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import com.developerecosystem.devpulse.application.cache.MonitoringSummaryCacheEvictor;
import com.developerecosystem.devpulse.application.security.ApiKeyManager;
import com.developerecosystem.devpulse.domain.error.ErrorEvent;
import com.developerecosystem.devpulse.domain.error.ErrorEventRepository;
import com.developerecosystem.devpulse.domain.error.ErrorLevel;
import com.developerecosystem.devpulse.domain.service.MonitoredService;
import com.developerecosystem.devpulse.domain.service.MonitoredServiceRepository;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@ConditionalOnProperty(prefix = "ecosystem.modules.devpulse", name = "enabled", havingValue = "true", matchIfMissing = true)
public class ErrorIngestionService {

    private final MonitoredServiceRepository serviceRepository;
    private final ErrorEventRepository errorEventRepository;
    private final ApiKeyManager apiKeyManager;
    private final IngestRateLimiter rateLimiter;
    private final MonitoringSummaryCacheEvictor cacheEvictor;

    public ErrorIngestionService(
            MonitoredServiceRepository serviceRepository,
            ErrorEventRepository errorEventRepository,
            ApiKeyManager apiKeyManager,
            IngestRateLimiter rateLimiter,
            MonitoringSummaryCacheEvictor cacheEvictor
    ) {
        this.serviceRepository = serviceRepository;
        this.errorEventRepository = errorEventRepository;
        this.apiKeyManager = apiKeyManager;
        this.rateLimiter = rateLimiter;
        this.cacheEvictor = cacheEvictor;
    }

    public ErrorEvent ingest(
            String apiKey,
            ErrorLevel level,
            String message,
            String stackTrace,
            Instant occurredAt
    ) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new InvalidApiKeyException();
        }

        MonitoredService service = serviceRepository.findByApiKeyHash(apiKeyManager.hash(apiKey))
                .filter(candidate -> apiKeyManager.matches(apiKey, candidate.apiKeyHash()))
                .orElseThrow(InvalidApiKeyException::new);

        rateLimiter.checkAllowed(service.id());

        ErrorEvent event = ErrorEvent.create(
                service.id(),
                level,
                message,
                stackTrace,
                occurredAt
        );
        ErrorEvent saved = errorEventRepository.save(event);

        if (service.projectId() != null) {
            cacheEvictor.evict(service.ownerId(), service.projectId());
        }
        return saved;
    }
}
