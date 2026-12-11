package com.developerecosystem.devpulse.api.service;

import com.developerecosystem.devpulse.domain.service.MonitoredService;
import java.time.Instant;
import java.util.UUID;

public record ServiceResponse(
        UUID id,
        UUID ownerId,
        UUID projectId,
        String name,
        Instant createdAt
) {

    public static ServiceResponse from(MonitoredService service) {
        return new ServiceResponse(
                service.id(),
                service.ownerId(),
                service.projectId(),
                service.name(),
                service.createdAt()
        );
    }
}
