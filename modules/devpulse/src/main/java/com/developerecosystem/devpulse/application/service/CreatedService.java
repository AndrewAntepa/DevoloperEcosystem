package com.developerecosystem.devpulse.application.service;

import com.developerecosystem.devpulse.domain.service.MonitoredService;
import java.util.Objects;

public record CreatedService(MonitoredService service, String apiKey) {

    public CreatedService {
        Objects.requireNonNull(service, "service must not be null");
        Objects.requireNonNull(apiKey, "apiKey must not be null");
    }
}
