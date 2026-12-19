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
        String fingerprint,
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
        if (fingerprint == null || fingerprint.isBlank()) {
            fingerprint = ErrorFingerprint.compute(level, message, stackTrace);
        }
    }

    public ErrorEvent(
            UUID id,
            UUID serviceId,
            ErrorLevel level,
            String message,
            String stackTrace,
            Instant occurredAt
    ) {
        this(
                id,
                serviceId,
                level,
                message,
                stackTrace,
                ErrorFingerprint.compute(level, message, stackTrace),
                occurredAt
        );
    }

    public static ErrorEvent create(
            UUID serviceId,
            ErrorLevel level,
            String message,
            String stackTrace,
            Instant occurredAt
    ) {
        String normalizedStackTrace = normalizeNullable(stackTrace);
        String normalizedMessage = message == null ? null : message.trim();
        return new ErrorEvent(
                UUID.randomUUID(),
                serviceId,
                level,
                normalizedMessage,
                normalizedStackTrace,
                ErrorFingerprint.compute(level, normalizedMessage, normalizedStackTrace),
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
