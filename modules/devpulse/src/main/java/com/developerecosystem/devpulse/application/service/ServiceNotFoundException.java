package com.developerecosystem.devpulse.application.service;

import java.util.UUID;

public class ServiceNotFoundException extends RuntimeException {

    public ServiceNotFoundException(UUID serviceId) {
        super("Service with id '%s' was not found".formatted(serviceId));
    }
}
