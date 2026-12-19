package com.developerecosystem.devpulse.infrastructure.persistence;

import com.developerecosystem.devpulse.domain.error.ErrorEvent;
import com.developerecosystem.devpulse.domain.error.ErrorLevel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "error_events", schema = "devpulse")
public class ErrorEventJpaEntity {

    @Id
    private UUID id;

    @Column(name = "service_id", nullable = false)
    private UUID serviceId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private ErrorLevel level;

    @Column(nullable = false, length = 1000)
    private String message;

    @Column(name = "stack_trace", columnDefinition = "TEXT")
    private String stackTrace;

    @Column(length = 64)
    private String fingerprint;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected ErrorEventJpaEntity() {
    }

    private ErrorEventJpaEntity(
            UUID id,
            UUID serviceId,
            ErrorLevel level,
            String message,
            String stackTrace,
            String fingerprint,
            Instant occurredAt
    ) {
        this.id = id;
        this.serviceId = serviceId;
        this.level = level;
        this.message = message;
        this.stackTrace = stackTrace;
        this.fingerprint = fingerprint;
        this.occurredAt = occurredAt;
    }

    static ErrorEventJpaEntity fromDomain(ErrorEvent event) {
        return new ErrorEventJpaEntity(
                event.id(),
                event.serviceId(),
                event.level(),
                event.message(),
                event.stackTrace(),
                event.fingerprint(),
                event.occurredAt()
        );
    }

    ErrorEvent toDomain() {
        return new ErrorEvent(
                id,
                serviceId,
                level,
                message,
                stackTrace,
                fingerprint,
                occurredAt
        );
    }
}
