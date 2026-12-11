package com.developerecosystem.appdock.infrastructure.persistence;

import com.developerecosystem.appdock.domain.server.Environment;
import com.developerecosystem.appdock.domain.server.Server;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "servers", schema = "appdock")
public class ServerJpaEntity {

    @Id
    private UUID id;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 255)
    private String name;

    @Column(nullable = false, length = 255)
    private String host;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    private Environment environment;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ServerJpaEntity() {
    }

    private ServerJpaEntity(
            UUID id,
            UUID ownerId,
            String name,
            String host,
            Environment environment,
            Instant createdAt
    ) {
        this.id = id;
        this.ownerId = ownerId;
        this.name = name;
        this.host = host;
        this.environment = environment;
        this.createdAt = createdAt;
    }

    static ServerJpaEntity fromDomain(Server server) {
        return new ServerJpaEntity(
                server.id(),
                server.ownerId(),
                server.name(),
                server.host(),
                server.environment(),
                server.createdAt()
        );
    }

    Server toDomain() {
        return new Server(
                id,
                ownerId,
                name,
                host,
                environment,
                createdAt
        );
    }
}
