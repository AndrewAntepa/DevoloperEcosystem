package com.developerecosystem.devpulse.api.error;

import com.developerecosystem.devpulse.domain.error.ErrorEvent;
import com.developerecosystem.devpulse.domain.error.ErrorLevel;
import java.time.Instant;
import java.util.UUID;

public record ErrorEventResponse(
        UUID id,
        UUID serviceId,
        ErrorLevel level,
        String message,
        String stackTrace,
        String fingerprint,
        Instant occurredAt
) {

    public static ErrorEventResponse from(ErrorEvent event) {
        return new ErrorEventResponse(
                event.id(),
                event.serviceId(),
                event.level(),
                event.message(),
                event.stackTrace(),
                event.fingerprint(),
                event.occurredAt()
        );
    }
}
