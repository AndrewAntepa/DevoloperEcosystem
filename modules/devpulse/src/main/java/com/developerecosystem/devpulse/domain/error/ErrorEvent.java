package com.developerecosystem.devpulse.domain.error;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public record ErrorEvent(
        UUID id,
        UUID serviceId,
        ErrorLevel level,
        String message,
        String stackTrace,
        Instant occurredAt
) {

    public ErrorEvent {
        Objects.requireNonNull(id, "id must not be null");
        Objects.requireNonNull(serviceId, "serviceId must not be null");
        Objects.requireNonNull(level, "level must not be null");
        Objects.requireNonNull(message, "message must not be null");
        Objects.requireNonNull(occurredAt, "occurredAt must not be null");

        message = message.trim();
        if (message.isEmpty()) {
            throw new IllegalArgumentException("message must not be blank");
        }
        if (message.length() > 1000) {
            throw new IllegalArgumentException("message must not exceed 1000 characters");
        }
        stackTrace = normalizeNullable(stackTrace);
        if (stackTrace != null && stackTrace.length() > 10000) {
            throw new IllegalArgumentException("stackTrace must not exceed 10000 characters");
        }
    }

    public static ErrorEvent create(
            UUID serviceId,
            ErrorLevel level,
            String message,
            String stackTrace,
            Instant occurredAt
    ) {
        return new ErrorEvent(
                UUID.randomUUID(),
                serviceId,
                level,
                message,
                stackTrace,
                occurredAt != null ? occurredAt : Instant.now()
        );
    }

    private static String normalizeNullable(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : value;
    }
}
