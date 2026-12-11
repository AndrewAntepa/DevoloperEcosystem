package com.developerecosystem.devpulse.api.service;

import com.developerecosystem.devpulse.application.service.CreatedService;
import com.developerecosystem.devpulse.domain.service.MonitoredService;
import java.time.Instant;
import java.util.UUID;

public record CreatedServiceResponse(
        UUID id,
        UUID ownerId,
        UUID projectId,
        String name,
        String apiKey,
        Instant createdAt
) {

    public static CreatedServiceResponse from(CreatedService created) {
        MonitoredService service = created.service();
        return new CreatedServiceResponse(
                service.id(),
                service.ownerId(),
                service.projectId(),
                service.name(),
                created.apiKey(),
                service.createdAt()
        );
    }
}
