package com.developerecosystem.devpulse.application.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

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

    public ErrorIngestionService(
            MonitoredServiceRepository serviceRepository,
            ErrorEventRepository errorEventRepository,
            ApiKeyManager apiKeyManager
    ) {
        this.serviceRepository = serviceRepository;
        this.errorEventRepository = errorEventRepository;
        this.apiKeyManager = apiKeyManager;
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
                .orElseThrow(InvalidApiKeyException::new);

        ErrorEvent event = ErrorEvent.create(
                service.id(),
                level,
                message,
                stackTrace,
                occurredAt
        );
        return errorEventRepository.save(event);
    }
}
