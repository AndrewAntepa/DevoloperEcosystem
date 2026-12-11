package com.developerecosystem.devpulse.application.service;

import java.util.UUID;

public interface IngestRateLimiter {

    void checkAllowed(UUID serviceId);
}
