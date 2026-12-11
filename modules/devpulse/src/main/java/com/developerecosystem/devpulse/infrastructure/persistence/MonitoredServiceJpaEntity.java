package com.developerecosystem.devpulse.infrastructure.persistence;

import com.developerecosystem.devpulse.domain.service.MonitoredService;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "monitored_services", schema = "devpulse")
public class MonitoredServiceJpaEntity {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(name = "project_id")
    private UUID projectId;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(name = "api_key_hash", nullable = false, unique = true, length = 64)
    private String apiKeyHash;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected MonitoredServiceJpaEntity() {
    }

    private MonitoredServiceJpaEntity(
            UUID id,
            UUID ownerId,
            UUID projectId,
            String name,
            String apiKeyHash,
            Instant createdAt
    ) {
        this.id = id;
        this.ownerId = ownerId;
        this.projectId = projectId;
        this.name = name;
        this.apiKeyHash = apiKeyHash;
        this.createdAt = createdAt;
    }

    static MonitoredServiceJpaEntity fromDomain(MonitoredService service) {
        return new MonitoredServiceJpaEntity(
                service.id(),
                service.ownerId(),
                service.projectId(),
                service.name(),
                service.apiKeyHash(),
                service.createdAt()
        );
    }

    MonitoredService toDomain() {
        return new MonitoredService(
                id,
                ownerId,
                projectId,
                name,
                apiKeyHash,
                createdAt
        );
    }
}
